#!/usr/bin/env python3
from __future__ import annotations

import argparse
import csv
import math
import os
import re
import sys
from decimal import Decimal
from pathlib import Path
from typing import Any


def build_spark(app_name: str):
    from pyspark.sql import SparkSession

    os.environ["PYSPARK_PYTHON"] = sys.executable
    os.environ["PYSPARK_DRIVER_PYTHON"] = sys.executable

    return (
        SparkSession.builder.appName(app_name)
        .master("local[1]")
        .config("spark.hadoop.fs.defaultFS", "file:///")
        .config("spark.sql.session.timeZone", "Asia/Shanghai")
        .config("spark.driver.host", "127.0.0.1")
        .config("spark.driver.bindAddress", "127.0.0.1")
        .config("spark.sql.shuffle.partitions", "2")
        .config("spark.default.parallelism", "1")
        .config("spark.python.worker.reuse", "true")
        .config("spark.ui.enabled", "false")
        .getOrCreate()
    )


def load_backend_config(config_path: Path) -> dict[str, object]:
    content = config_path.read_text(encoding="utf-8")
    url_match = re.search(r"url:\s*jdbc:mysql://([^:/?]+)(?::(\d+))?/([^?\s]+)", content)
    user_match = re.search(r"username:\s*(\S+)", content)
    password_match = re.search(r"password:\s*(\S+)", content)
    if not url_match or not user_match or not password_match:
        raise ValueError(f"无法从配置文件解析 MySQL 连接信息: {config_path}")
    return {
        "host": url_match.group(1),
        "port": int(url_match.group(2) or "3306"),
        "database": url_match.group(3),
        "user": user_match.group(1),
        "password": password_match.group(1),
    }


def normalize_text(value: Any) -> str:
    if value is None:
        return ""
    return re.sub(r"\s+", " ", str(value).strip())


def decimal_to_str(value: Any) -> str:
    if value is None:
        return ""
    decimal_value = Decimal(str(value)).quantize(Decimal("0.01"))
    return format(decimal_value, "f")


def write_predictions_csv(rows: list[dict[str, Any]], output_path: Path, fieldnames: list[str]) -> None:
    output_path.parent.mkdir(parents=True, exist_ok=True)
    with output_path.open("w", encoding="utf-8-sig", newline="") as handle:
        writer = csv.DictWriter(handle, fieldnames=fieldnames)
        writer.writeheader()
        for row in rows:
            writer.writerow(row)


def write_predictions_to_mysql(
    rows: list[dict[str, Any]],
    db_config: dict[str, object],
    source_name: str,
) -> tuple[int, int]:
    import pymysql

    connection = pymysql.connect(
        host=str(db_config["host"]),
        port=int(db_config["port"]),
        user=str(db_config["user"]),
        password=str(db_config["password"]),
        database=str(db_config["database"]),
        charset="utf8mb4",
        autocommit=False,
    )

    inserted_count = 0
    matched_car_count = 0

    try:
        with connection.cursor() as cursor:
            cursor.execute(
                "SELECT id, title, reg_year, mileage, price FROM car"
            )
            car_map: dict[tuple[str, int, int, str], int] = {}
            for car_id, title, reg_year, mileage, price in cursor.fetchall():
                key = (
                    normalize_text(title),
                    int(reg_year),
                    int(mileage),
                    decimal_to_str(price),
                )
                car_map.setdefault(key, int(car_id))

            cursor.execute("DELETE FROM price_prediction WHERE source = %s", (source_name,))

            for row in rows:
                car_key = (
                    normalize_text(row["title"]),
                    int(row["reg_year"]),
                    int(row["mileage"]),
                    decimal_to_str(row["price"]),
                )
                car_id = car_map.get(car_key)
                if car_id is not None:
                    matched_car_count += 1

                cursor.execute(
                    """
                    INSERT INTO price_prediction
                    (car_id, brand, model, reg_year, mileage, predicted_price, confidence_score, source)
                    VALUES (%s, %s, %s, %s, %s, %s, %s, %s)
                    """,
                    (
                        car_id,
                        row["brand"],
                        row["model"],
                        int(row["reg_year"]),
                        int(row["mileage"]),
                        Decimal(str(row["predicted_price"])),
                        Decimal(str(row["confidence_score"])),
                        source_name,
                    ),
                )
                inserted_count += 1

        connection.commit()
    finally:
        connection.close()

    return inserted_count, matched_car_count


def main() -> None:
    try:
        from pyspark.ml import Pipeline
        from pyspark.ml.evaluation import RegressionEvaluator
        from pyspark.ml.feature import OneHotEncoder, StringIndexer, VectorAssembler
        from pyspark.ml.regression import LinearRegression
        from pyspark.sql import functions as F
    except ModuleNotFoundError as exc:
        if exc.name == "numpy":
            raise SystemExit(
                "缺少依赖 numpy。请先执行: pip install -r requirements.txt 或 pip install numpy"
            ) from exc
        if exc.name and exc.name.startswith("pyspark"):
            raise SystemExit(
                "缺少依赖 pyspark。请先执行: pip install -r requirements.txt"
            ) from exc
        raise

    parser = argparse.ArgumentParser(description="Train Spark MLlib price model from vehicles_cleaned.csv")
    script_dir = Path(__file__).resolve().parent
    parser.add_argument("--input", default=str(script_dir / "data" / "etl" / "vehicles_cleaned.csv"))
    parser.add_argument("--output-dir", default=str(script_dir / "data" / "models"))
    parser.add_argument(
        "--db-config",
        default=str(
            script_dir.parent / "used-car-trade-system" / "backend" / "src" / "main" / "resources" / "application.yml"
        ),
    )
    parser.add_argument("--mysql-host")
    parser.add_argument("--mysql-port", type=int)
    parser.add_argument("--mysql-database")
    parser.add_argument("--mysql-user")
    parser.add_argument("--mysql-password")
    parser.add_argument("--prediction-source", default="spark_mllib_batch")
    parser.add_argument("--skip-mysql", action="store_true", help="只输出本地文件，不写 price_prediction 表")
    args = parser.parse_args()

    input_path = Path(args.input).resolve()
    output_dir = Path(args.output_dir).resolve()
    output_dir.mkdir(parents=True, exist_ok=True)

    db_config = load_backend_config(Path(args.db_config).resolve())
    overrides = {
        "host": args.mysql_host,
        "port": args.mysql_port,
        "database": args.mysql_database,
        "user": args.mysql_user,
        "password": args.mysql_password,
    }
    for key, value in overrides.items():
        if value is not None:
            db_config[key] = value

    spark = build_spark("used-car-train-model")

    try:
        raw_dataset = (
            spark.read.option("header", True)
            .option("inferSchema", True)
            .csv(str(input_path))
        )

        dataset = (
            raw_dataset
            .withColumn("record_id", (F.monotonically_increasing_id() + F.lit(1)).cast("long"))
            .withColumn("brand", F.when(F.trim(F.col("brand")) == "", None).otherwise(F.trim(F.col("brand"))))
            .withColumn("model", F.when(F.trim(F.col("model")) == "", None).otherwise(F.trim(F.col("model"))))
            .withColumn("title", F.when(F.trim(F.col("title")) == "", None).otherwise(F.trim(F.col("title"))))
            .withColumn("gearbox", F.when(F.trim(F.col("gearbox")) == "", None).otherwise(F.trim(F.col("gearbox"))))
            .withColumn(
                "fuel_type",
                F.when(F.trim(F.col("fuel_type").cast("string")) == "", None).otherwise(
                    F.trim(F.col("fuel_type").cast("string"))
                ),
            )
            .withColumn("brand", F.coalesce(F.col("brand"), F.lit("未知品牌")))
            .withColumn("model", F.coalesce(F.col("model"), F.lit("未知车型")))
            .withColumn("title", F.coalesce(F.col("title"), F.concat_ws(" ", F.col("brand"), F.col("model"))))
            .withColumn("gearbox", F.coalesce(F.col("gearbox"), F.lit("未标注")))
            .withColumn("fuel_type", F.coalesce(F.col("fuel_type"), F.lit("未知")))
            .withColumn("reg_year", F.col("reg_year").cast("int"))
            .withColumn("mileage", F.col("mileage").cast("int"))
            .withColumn("price", F.col("price").cast("double"))
            .filter(F.col("brand").isNotNull() & F.col("model").isNotNull())
            .filter(F.col("reg_year").isNotNull() & F.col("mileage").isNotNull() & F.col("price").isNotNull())
            .filter(F.col("price").between(1000, 5000000))
            .filter(F.col("mileage").between(0, 800000))
            .filter(F.col("reg_year").between(2000, 2030))
        )

        row_count = dataset.count()
        if row_count < 2:
            raise SystemExit(f"可用于训练的样本不足，当前仅有 {row_count} 条: {input_path}")

        train_df, test_df = dataset.randomSplit([0.8, 0.2], seed=42)
        if train_df.count() == 0:
            train_df = dataset
        if test_df.count() == 0:
            test_df = dataset

        categorical = ["brand", "model", "gearbox", "fuel_type"]
        indexers = [
            StringIndexer(inputCol=column, outputCol=f"{column}_idx", handleInvalid="keep")
            for column in categorical
        ]
        encoder = OneHotEncoder(
            inputCols=[f"{column}_idx" for column in categorical],
            outputCols=[f"{column}_vec" for column in categorical],
            handleInvalid="keep",
        )
        assembler = VectorAssembler(
            inputCols=["reg_year", "mileage"] + [f"{column}_vec" for column in categorical],
            outputCol="features",
        )
        regressor = LinearRegression(
            featuresCol="features",
            labelCol="price",
            maxIter=50,
            regParam=0.05,
        )
        pipeline = Pipeline(stages=indexers + [encoder, assembler, regressor])

        model = pipeline.fit(train_df)

        predicted_test = model.transform(test_df)
        rmse = RegressionEvaluator(
            labelCol="price",
            predictionCol="prediction",
            metricName="rmse",
        ).evaluate(predicted_test)
        r2 = RegressionEvaluator(
            labelCol="price",
            predictionCol="prediction",
            metricName="r2",
        ).evaluate(predicted_test)
        confidence = max(0.55, min(0.95, r2 if not math.isnan(r2) else 0.55))

        fieldnames = [
            "record_id",
            "brand",
            "model",
            "reg_year",
            "mileage",
            "price",
            "predicted_price",
            "confidence_score",
            "source",
            "title",
            "source_file",
        ]
        predictions_df = (
            model.transform(dataset)
            .withColumn("predicted_price", F.round(F.col("prediction"), 2))
            .withColumn("confidence_score", F.lit(round(confidence, 2)))
            .withColumn("source", F.lit(args.prediction_source))
            .select(*fieldnames)
        )

        prediction_rows: list[dict[str, Any]] = []
        for row in predictions_df.toLocalIterator():
            prediction_rows.append(
                {
                    "record_id": int(row["record_id"]),
                    "brand": normalize_text(row["brand"]),
                    "model": normalize_text(row["model"]),
                    "reg_year": int(row["reg_year"]),
                    "mileage": int(row["mileage"]),
                    "price": round(float(row["price"]), 2),
                    "predicted_price": round(float(row["predicted_price"]), 2),
                    "confidence_score": round(float(row["confidence_score"]), 2),
                    "source": normalize_text(row["source"]),
                    "title": normalize_text(row["title"]),
                    "source_file": normalize_text(row["source_file"]),
                }
            )

        csv_output = output_dir / "predictions.csv"
        write_predictions_csv(prediction_rows, csv_output, fieldnames)

        mysql_inserted = 0
        mysql_matched_car = 0
        if not args.skip_mysql:
            mysql_inserted, mysql_matched_car = write_predictions_to_mysql(
                prediction_rows,
                db_config,
                args.prediction_source,
            )

        print(
            f"[train-model] input={input_path} rows={row_count} "
            f"rmse={round(rmse, 4)} r2={round(r2, 4)} confidence={round(confidence, 2)} "
            f"predictions={csv_output} mysql_inserted={mysql_inserted} mysql_matched_car={mysql_matched_car}"
        )
    except Exception as exc:
        message = str(exc)
        if "HADOOP_HOME and hadoop.home.dir are unset" in message:
            raise SystemExit(
                "当前环境缺少 HADOOP_HOME/winutils。脚本已经避免 Spark 文件写出；如果仍然出现这个错误，请确认运行的是最新版本的 train_price_model.py。"
            ) from exc
        raise
    finally:
        spark.stop()


if __name__ == "__main__":
    main()

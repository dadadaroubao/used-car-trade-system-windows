#!/usr/bin/env python3
from __future__ import annotations

import argparse
import os
import re
import sys
from datetime import datetime
from pathlib import Path

from pyspark.sql import SparkSession
from pyspark.sql import functions as F


PRICE_BUCKETS = [
    ("5万以下", 0, 50000),
    ("5万-10万", 50000, 100000),
    ("10万-15万", 100000, 150000),
    ("15万-20万", 150000, 200000),
    ("20万以上", 200000, None),
]


def load_mysql_config(config_path: Path) -> dict[str, object]:
    content = config_path.read_text(encoding="utf-8")
    url_match = re.search(r"url:\s*jdbc:mysql://([^:/?]+)(?::(\d+))?/([^?\s]+)", content)
    user_match = re.search(r"username:\s*(\S+)", content)
    password_match = re.search(r"password:\s*(\S+)", content)
    if not url_match or not user_match or not password_match:
        raise ValueError(f"Could not parse MySQL config from {config_path}")
    return {
        "host": url_match.group(1),
        "port": int(url_match.group(2) or "3306"),
        "database": url_match.group(3),
        "user": user_match.group(1),
        "password": password_match.group(1),
    }


def build_spark(app_name: str) -> SparkSession:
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


def build_price_bucket_expr() -> F.Column:
    expr = F.lit("其他")
    for label, minimum, maximum in reversed(PRICE_BUCKETS):
        condition = F.col("price") >= F.lit(float(minimum))
        if maximum is not None:
            condition = condition & (F.col("price") < F.lit(float(maximum)))
        expr = F.when(condition, F.lit(label)).otherwise(expr)
    return expr


def write_mysql_tables(mysql_conf: dict[str, object], batch_no: str, payloads: dict[str, list[dict[str, object]]]) -> None:
    import pymysql

    connection = pymysql.connect(
        host=str(mysql_conf["host"]),
        port=int(mysql_conf["port"]),
        user=str(mysql_conf["user"]),
        password=str(mysql_conf["password"]),
        database=str(mysql_conf["database"]),
        charset="utf8mb4",
        autocommit=False,
    )
    try:
        with connection.cursor() as cursor:
            cursor.execute("DELETE FROM analytics_brand_distribution WHERE batch_no = %s", (batch_no,))
            cursor.execute("DELETE FROM analytics_price_bucket WHERE batch_no = %s", (batch_no,))
            cursor.execute("DELETE FROM analytics_year_trend WHERE batch_no = %s", (batch_no,))
            cursor.execute("DELETE FROM analytics_mileage_scatter WHERE batch_no = %s", (batch_no,))

            cursor.executemany(
                """
                INSERT INTO analytics_brand_distribution
                (batch_no, brand, vehicle_count, sort_order, created_at)
                VALUES (%s, %s, %s, %s, NOW())
                """,
                [
                    (batch_no, row["brand"], int(row["vehicle_count"]), int(row["sort_order"]))
                    for row in payloads["brand_distribution"]
                ],
            )

            cursor.executemany(
                """
                INSERT INTO analytics_price_bucket
                (batch_no, bucket_label, min_price, max_price, vehicle_count, sort_order, created_at)
                VALUES (%s, %s, %s, %s, %s, %s, NOW())
                """,
                [
                    (
                        batch_no,
                        row["bucket_label"],
                        float(row["min_price"]),
                        None if row["max_price"] is None else float(row["max_price"]),
                        int(row["vehicle_count"]),
                        int(row["sort_order"]),
                    )
                    for row in payloads["price_distribution"]
                ],
            )

            cursor.executemany(
                """
                INSERT INTO analytics_year_trend
                (batch_no, reg_year, vehicle_count, avg_price, sort_order, created_at)
                VALUES (%s, %s, %s, %s, %s, NOW())
                """,
                [
                    (
                        batch_no,
                        int(row["reg_year"]),
                        int(row["vehicle_count"]),
                        float(row["avg_price"]),
                        int(row["sort_order"]),
                    )
                    for row in payloads["year_trend"]
                ],
            )

            cursor.executemany(
                """
                INSERT INTO analytics_mileage_scatter
                (batch_no, title, brand, mileage, price, fuel_type, city, sort_order, created_at)
                VALUES (%s, %s, %s, %s, %s, %s, %s, %s, NOW())
                """,
                [
                    (
                        batch_no,
                        row["title"],
                        row["brand"],
                        int(row["mileage"]),
                        float(row["price"]),
                        int(row["fuel_type"]),
                        row["city"],
                        int(row["sort_order"]),
                    )
                    for row in payloads["mileage_scatter"]
                ],
            )

        connection.commit()
    finally:
        connection.close()


def main() -> None:
    parser = argparse.ArgumentParser(description="Run Spark analytics and write the result directly into MySQL")
    script_dir = Path(__file__).resolve().parent
    parser.add_argument("--input", default=str(script_dir / "data" / "etl" / "vehicles_cleaned.csv"))
    parser.add_argument(
        "--db-config",
        default=str(script_dir.parent / "used-car-trade-system" / "backend" / "src" / "main" / "resources" / "application.yml"),
    )
    parser.add_argument("--mysql-host")
    parser.add_argument("--mysql-port", type=int)
    parser.add_argument("--mysql-database")
    parser.add_argument("--mysql-user")
    parser.add_argument("--mysql-password")
    parser.add_argument("--skip-mysql", action="store_true")
    args = parser.parse_args()

    input_path = Path(args.input).resolve()
    db_config_path = Path(args.db_config).resolve()

    mysql_conf = load_mysql_config(db_config_path)
    overrides = {
        "host": args.mysql_host,
        "port": args.mysql_port,
        "database": args.mysql_database,
        "user": args.mysql_user,
        "password": args.mysql_password,
    }
    for key, value in overrides.items():
        if value is not None:
            mysql_conf[key] = value

    spark = build_spark("used-car-analytics")
    raw_dataset = (
        spark.read.option("header", True)
        .option("inferSchema", True)
        .csv(str(input_path))
    )
    current_year = datetime.now().year

    dataset = (
        raw_dataset.withColumn("price", F.col("price").cast("double"))
        .withColumn("mileage", F.col("mileage").cast("int"))
        .withColumn("reg_year", F.col("reg_year").cast("int"))
        .withColumn("fuel_type", F.col("fuel_type").cast("int"))
        .filter(F.col("title").isNotNull() & F.col("brand").isNotNull())
        .filter(F.col("price").isNotNull() & F.col("mileage").isNotNull() & F.col("reg_year").isNotNull())
        .filter(F.col("price").between(1, 5000000))
        .filter(F.col("mileage").between(0, 800000))
        .filter(F.col("reg_year").between(2000, current_year + 1))
    )

    batch_no = datetime.now().strftime("%Y%m%d%H%M%S")

    brand_rows = [
        {
            "brand": row["brand"],
            "vehicle_count": int(row["vehicle_count"]),
            "sort_order": index,
        }
        for index, row in enumerate(
            dataset.groupBy("brand")
            .agg(F.count("*").alias("vehicle_count"))
            .orderBy(F.desc("vehicle_count"), F.asc("brand"))
            .limit(12)
            .collect(),
            start=1,
        )
    ]

    bucketed = dataset.withColumn("bucket_label", build_price_bucket_expr())
    bucket_lookup = {label: (minimum, maximum, index) for index, (label, minimum, maximum) in enumerate(PRICE_BUCKETS, start=1)}
    raw_price_rows = bucketed.groupBy("bucket_label").agg(F.count("*").alias("vehicle_count")).collect()
    price_rows = [
        {
            "bucket_label": label,
            "min_price": bucket_lookup[label][0],
            "max_price": bucket_lookup[label][1],
            "vehicle_count": next((int(row["vehicle_count"]) for row in raw_price_rows if row["bucket_label"] == label), 0),
            "sort_order": bucket_lookup[label][2],
        }
        for label, _, _ in PRICE_BUCKETS
    ]

    year_rows = [
        {
            "reg_year": int(row["reg_year"]),
            "vehicle_count": int(row["vehicle_count"]),
            "avg_price": round(float(row["avg_price"]), 2),
            "sort_order": index,
        }
        for index, row in enumerate(
            dataset.groupBy("reg_year")
            .agg(F.count("*").alias("vehicle_count"), F.avg("price").alias("avg_price"))
            .filter(F.col("reg_year").isNotNull())
            .orderBy(F.asc("reg_year"))
            .collect(),
            start=1,
        )
    ]

    scatter_rows = [
        {
            "title": row["title"],
            "brand": row["brand"],
            "mileage": int(row["mileage"]),
            "price": round(float(row["price"]), 2),
            "fuel_type": int(row["fuel_type"] or 0),
            "city": row["city"] or "",
            "sort_order": index,
        }
        for index, row in enumerate(
            dataset.select("title", "brand", "mileage", "price", "fuel_type", "city")
            .orderBy(F.desc("price"), F.asc("mileage"))
            .limit(80)
            .collect(),
            start=1,
        )
    ]

    payloads = {
        "brand_distribution": brand_rows,
        "price_distribution": price_rows,
        "year_trend": year_rows,
        "mileage_scatter": scatter_rows,
    }

    if not args.skip_mysql:
        write_mysql_tables(mysql_conf, batch_no, payloads)

    print(
        f"[analytics] batch={batch_no} "
        f"brand_rows={len(brand_rows)} "
        f"price_rows={len(price_rows)} "
        f"year_rows={len(year_rows)} "
        f"scatter_rows={len(scatter_rows)}"
    )
    spark.stop()


if __name__ == "__main__":
    main()

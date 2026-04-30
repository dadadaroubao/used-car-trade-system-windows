#!/usr/bin/env python3
from __future__ import annotations

import argparse
import csv
import json
import os
import re
import sys
from datetime import datetime
from pathlib import Path
from typing import Any

from pyspark.sql import SparkSession
from pyspark.sql import functions as F
from pyspark.sql import types as T


CITY_BY_CODE = {
    "bj": "北京",
    "sh": "上海",
    "gz": "广州",
    "sz": "深圳",
    "hz": "杭州",
    "cd": "成都",
    "cq": "重庆",
    "wh": "武汉",
    "su": "苏州",
}


def normalize_text(column: F.Column) -> F.Column:
    return F.when(
        column.isNull() | (F.trim(column) == ""),
        F.lit(None),
    ).otherwise(F.regexp_replace(F.trim(column), r"\s+", " "))


def safe_cast(column: F.Column, data_type: str) -> F.Column:
    return F.when(
        column.isNull() | (F.trim(column) == ""),
        F.lit(None),
    ).otherwise(column.cast(data_type))


def normalize_python_text(value: Any) -> str | None:
    if value is None:
        return None
    text = re.sub(r"\s+", " ", str(value).strip())
    return text or None


def parse_numeric_text(value: Any) -> float | None:
    text = normalize_python_text(value)
    if not text:
        return None
    matched = re.search(r"-?\d+(?:\.\d+)?", text.replace(",", ""))
    if not matched:
        return None
    try:
        return float(matched.group())
    except ValueError:
        return None


def extract_mileage_from_text(value: Any) -> int | None:
    text = normalize_python_text(value)
    if not text:
        return None

    wan_match = re.search(r"(\d+(?:\.\d+)?)\s*万\s*公里", text, flags=re.IGNORECASE)
    if wan_match:
        return int(round(float(wan_match.group(1)) * 10000))

    km_match = re.search(r"(\d+(?:\.\d+)?)\s*公里", text, flags=re.IGNORECASE)
    if km_match:
        return int(round(float(km_match.group(1))))

    return None


def extract_price_from_text(value: Any) -> float | None:
    text = normalize_python_text(value)
    if not text:
        return None

    wan_match = re.search(r"(\d+(?:\.\d+)?)\s*万(?!\s*公里)", text, flags=re.IGNORECASE)
    if wan_match:
        return round(float(wan_match.group(1)) * 10000, 2)

    yuan_match = re.search(r"(\d+(?:\.\d+)?)\s*元", text, flags=re.IGNORECASE)
    if yuan_match:
        return round(float(yuan_match.group(1)), 2)

    w_match = re.search(r"(\d+(?:\.\d+)?)\s*w\b", text, flags=re.IGNORECASE)
    if w_match:
        return round(float(w_match.group(1)) * 10000, 2)

    return None


def has_suspicious_small_number_token(text: str | None, value: int) -> bool:
    if not text or value <= 0 or value >= 1000:
        return False

    lowered = text.lower()
    token = str(value)

    patterns = (
        rf"(?<!\d)0*{token}(?:\.\d+)?\s*(km|kwh|kw|ah|t|l)(?![a-z])",
        rf"[a-z]+\s*0*{token}(?!\d)",
        rf"(?<!\d)0*{token}(?=\s*(座|挡|驱|版|air|pro|max|plus)|\D|$)",
    )
    return any(re.search(pattern, lowered, flags=re.IGNORECASE) for pattern in patterns)


def validate_mileage_candidate(
    raw_value: Any,
    title: Any,
    description: Any,
    reg_year: Any,
    current_year: int,
) -> int | None:
    candidate = parse_numeric_text(raw_value)
    if candidate is None:
        return None

    combined_text = " ".join(filter(None, [normalize_python_text(title), normalize_python_text(description)]))
    raw_text = normalize_python_text(raw_value) or ""
    rounded = int(round(candidate))

    if 1990 <= candidate <= current_year + 1 and reg_year is not None and rounded == int(reg_year):
        return None

    if candidate < 1000:
        if has_suspicious_small_number_token(combined_text, rounded):
            return None
        if candidate < 100 and "公里" not in raw_text:
            return None

    if not 0 <= candidate <= 1500000:
        return None

    return rounded


def validate_price_candidate(
    raw_value: Any,
    title: Any,
    description: Any,
    reg_year: Any,
    current_year: int,
) -> float | None:
    candidate = parse_numeric_text(raw_value)
    if candidate is None:
        return None

    combined_text = " ".join(filter(None, [normalize_python_text(title), normalize_python_text(description)]))
    raw_text = (normalize_python_text(raw_value) or "").lower()
    rounded = int(round(candidate))

    if 1990 <= candidate <= current_year + 1 and reg_year is not None and rounded == int(reg_year):
        return None

    if candidate < 1000:
        if not any(unit in raw_text for unit in ("万", "w", "元")):
            return None
        if has_suspicious_small_number_token(combined_text, rounded):
            return None

    if not 1000 <= candidate <= 5000000:
        return None

    return round(candidate, 2)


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


def build_city_map() -> F.Column:
    entries: list[F.Column] = []
    for key, value in CITY_BY_CODE.items():
        entries.extend([F.lit(key), F.lit(value)])
    return F.create_map(*entries)


def write_csv(path: Path, fieldnames: list[str], rows: list[dict[str, object]]) -> None:
    with path.open("w", encoding="utf-8-sig", newline="") as handle:
        writer = csv.DictWriter(handle, fieldnames=fieldnames)
        writer.writeheader()
        for row in rows:
            writer.writerow({
                field: "" if row.get(field) is None else row.get(field)
                for field in fieldnames
            })


def main() -> None:
    parser = argparse.ArgumentParser(description="Clean scraped Guazi CSV files into Spark ETL outputs")
    script_dir = Path(__file__).resolve().parent
    parser.add_argument("--input-dir", default=str(script_dir / "data" / "sources"))
    parser.add_argument("--output-dir", default=str(script_dir / "data" / "etl"))
    parser.add_argument("--glob", default="*.csv")
    args = parser.parse_args()

    input_dir = Path(args.input_dir).resolve()
    output_dir = Path(args.output_dir).resolve()
    output_dir.mkdir(parents=True, exist_ok=True)

    all_source_files = sorted(path for path in input_dir.glob(args.glob) if path.is_file())
    if not all_source_files:
        raise SystemExit(f"No source CSV files found in {input_dir}")

    canonical_names = {
        path.name
        for path in all_source_files
        if not re.search(r"_\d{8}_\d{6}\.csv$", path.name)
    }
    source_files: list[Path] = []
    skipped_snapshot_files: list[str] = []
    for path in all_source_files:
        match = re.match(r"(.+)_\d{8}_\d{6}\.csv$", path.name)
        if match and f"{match.group(1)}.csv" in canonical_names:
            skipped_snapshot_files.append(path.name)
            continue
        source_files.append(path)

    spark = build_spark("used-car-source-etl")
    current_year = datetime.now().year
    city_map = build_city_map()

    mileage_from_text_udf = F.udf(extract_mileage_from_text, T.IntegerType())
    price_from_text_udf = F.udf(extract_price_from_text, T.DoubleType())
    mileage_validator_udf = F.udf(
        lambda raw_value, title, description, reg_year: validate_mileage_candidate(
            raw_value,
            title,
            description,
            reg_year,
            current_year,
        ),
        T.IntegerType(),
    )
    price_validator_udf = F.udf(
        lambda raw_value, title, description, reg_year: validate_price_candidate(
            raw_value,
            title,
            description,
            reg_year,
            current_year,
        ),
        T.DoubleType(),
    )

    schema = T.StructType([
        T.StructField("brand", T.StringType(), True),
        T.StructField("model", T.StringType(), True),
        T.StructField("reg_year", T.StringType(), True),
        T.StructField("mileage", T.StringType(), True),
        T.StructField("price", T.StringType(), True),
        T.StructField("gearbox", T.StringType(), True),
        T.StructField("fuel_type", T.StringType(), True),
        T.StructField("city", T.StringType(), True),
        T.StructField("color", T.StringType(), True),
        T.StructField("title", T.StringType(), True),
        T.StructField("description", T.StringType(), True),
    ])

    raw = (
        spark.read.option("header", True)
        .schema(schema)
        .csv([str(path) for path in source_files])
        .withColumn("source_file", F.regexp_extract(F.input_file_name(), r"([^/\\]+)$", 1))
    )

    prepared = (
        raw.select(
            normalize_text(F.col("brand")).alias("brand_raw"),
            normalize_text(F.col("model")).alias("model_raw"),
            normalize_text(F.col("reg_year")).alias("reg_year_raw"),
            normalize_text(F.col("mileage")).alias("mileage_raw"),
            normalize_text(F.col("price")).alias("price_raw"),
            normalize_text(F.col("gearbox")).alias("gearbox_raw"),
            normalize_text(F.col("fuel_type")).alias("fuel_type_raw"),
            normalize_text(F.col("city")).alias("city_raw"),
            normalize_text(F.col("color")).alias("color_raw"),
            normalize_text(F.col("title")).alias("title"),
            normalize_text(F.col("description")).alias("description_raw"),
            F.col("source_file"),
        )
        .withColumn("description", F.coalesce(F.col("description_raw"), F.col("title")))
        .withColumn("source_city_code", F.regexp_extract(F.col("source_file"), r"guazi_([a-z]+)_", 1))
        .withColumn("city_from_file", city_map[F.col("source_city_code")])
        .withColumn(
            "fuel_type_from_file",
            F.when(F.col("source_file").contains("_gasoline"), F.lit(1))
            .when(F.col("source_file").contains("_ev"), F.lit(2))
            .when(F.col("source_file").contains("_hybrid"), F.lit(3)),
        )
        .withColumn("title_prefix", normalize_text(F.regexp_extract(F.col("title"), r"^(.*?)(?:(?:19|20)\d{2}款?)", 1)))
        .withColumn(
            "model_from_title",
            F.when(
                F.col("title_prefix").isNotNull() & F.col("brand_raw").isNotNull() & F.expr("title_prefix like concat(brand_raw, '%')"),
                normalize_text(F.expr("substring(title_prefix, length(brand_raw) + 1, 1000)")),
            ).otherwise(F.col("title_prefix")),
        )
        .withColumn(
            "brand",
            F.coalesce(
                F.col("brand_raw"),
                normalize_text(F.regexp_extract(F.col("title"), r"^([A-Za-z0-9\u4e00-\u9fff\-\(\)]+)", 1)),
            ),
        )
        .withColumn("model_base", F.coalesce(F.col("model_raw"), F.col("model_from_title")))
        .withColumn("model_step1", normalize_text(F.regexp_replace(F.col("model_base"), r"^(汽车|新能源)\s*", "")))
        .withColumn("model_step2", normalize_text(F.regexp_replace(F.col("model_step1"), r"^(\S+)\s+\1\s+", "$1 ")))
        .withColumn("model", F.coalesce(F.col("model_step2"), F.col("model_raw"), F.col("title_prefix")))
        .withColumn("reg_year_raw_num", safe_cast(F.regexp_extract(F.col("reg_year_raw"), r"((?:19|20)\d{2})", 1), "int"))
        .withColumn("reg_year_title_num", safe_cast(F.regexp_extract(F.col("title"), r"((?:19|20)\d{2})", 1), "int"))
        .withColumn("reg_year_candidate", F.coalesce(F.col("reg_year_raw_num"), F.col("reg_year_title_num")))
        .withColumn(
            "reg_year",
            F.when(
                F.col("reg_year_candidate").between(1990, current_year + 1),
                F.col("reg_year_candidate"),
            ),
        )
        .withColumn(
            "mileage_raw_value",
            mileage_validator_udf(
                F.col("mileage_raw"),
                F.col("title"),
                F.col("description"),
                F.col("reg_year"),
            ),
        )
        .withColumn("mileage_text_value", mileage_from_text_udf(F.col("description")))
        .withColumn("mileage", F.coalesce(F.col("mileage_raw_value"), F.col("mileage_text_value")))
        .withColumn(
            "price_raw_value",
            price_validator_udf(
                F.col("price_raw"),
                F.col("title"),
                F.col("description"),
                F.col("reg_year"),
            ),
        )
        .withColumn("price_text_value", price_from_text_udf(F.col("description")))
        .withColumn("price", F.coalesce(F.col("price_raw_value"), F.col("price_text_value")))
        .withColumn(
            "fuel_type",
            F.coalesce(
                safe_cast(F.regexp_extract(F.col("fuel_type_raw"), r"([123])", 1), "int"),
                F.col("fuel_type_from_file"),
            ),
        )
        .withColumn("city", F.coalesce(F.col("city_raw"), F.col("city_from_file")))
    )

    cleaned = (
        prepared.select(
            "brand",
            "model",
            "reg_year",
            "mileage",
            "price",
            F.coalesce(F.col("gearbox_raw"), F.lit("")).alias("gearbox"),
            "fuel_type",
            "city",
            F.coalesce(F.col("color_raw"), F.lit("")).alias("color"),
            "title",
            "description",
            "source_file",
            "source_city_code",
        )
        .filter(F.col("title").isNotNull())
        .filter(F.col("fuel_type").isin(1, 2, 3))
        .dropDuplicates(["title", "reg_year", "mileage", "price", "fuel_type", "city"])
        .persist()
    )

    raw_count = raw.count()
    cleaned_count = cleaned.count()
    metrics_row = cleaned.agg(
        F.sum(F.when(F.col("model").isNull(), 1).otherwise(0)).alias("missing_model_count"),
        F.sum(F.when(F.col("brand").isNull(), 1).otherwise(0)).alias("missing_brand_count"),
        F.sum(F.when(F.col("reg_year").isNull(), 1).otherwise(0)).alias("missing_reg_year_count"),
        F.sum(F.when(F.col("mileage").isNull(), 1).otherwise(0)).alias("missing_mileage_count"),
        F.sum(F.when(F.col("price").isNull(), 1).otherwise(0)).alias("missing_price_count"),
        F.sum(F.when(F.col("city").isNull(), 1).otherwise(0)).alias("missing_city_count"),
    ).first()

    cleaned_rows = [
        row.asDict()
        for row in cleaned.orderBy("source_file", "title").toLocalIterator()
    ]
    source_count_rows = [
        row.asDict()
        for row in cleaned.groupBy("source_file").count().orderBy("source_file").collect()
    ]

    summary = {
        "source_file_count": len(source_files),
        "skipped_snapshot_file_count": len(skipped_snapshot_files),
        "raw_row_count": raw_count,
        "cleaned_row_count": cleaned_count,
        "deduplicated_row_count": raw_count - cleaned_count,
        "missing_brand_count": int(metrics_row["missing_brand_count"]),
        "missing_model_count": int(metrics_row["missing_model_count"]),
        "missing_reg_year_count": int(metrics_row["missing_reg_year_count"]),
        "missing_mileage_count": int(metrics_row["missing_mileage_count"]),
        "missing_price_count": int(metrics_row["missing_price_count"]),
        "missing_city_count": int(metrics_row["missing_city_count"]),
        "outputs": [
            "vehicles_cleaned.csv",
            "source_counts.csv",
            "etl_summary.json",
        ],
        "skipped_snapshot_files": skipped_snapshot_files,
        "sources": [path.name for path in source_files],
    }
    (output_dir / "etl_summary.json").write_text(json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8")

    write_csv(
        output_dir / "vehicles_cleaned.csv",
        [
            "brand",
            "model",
            "reg_year",
            "mileage",
            "price",
            "gearbox",
            "fuel_type",
            "city",
            "color",
            "title",
            "description",
            "source_file",
            "source_city_code",
        ],
        cleaned_rows,
    )
    write_csv(
        output_dir / "source_counts.csv",
        ["source_file", "count"],
        source_count_rows,
    )

    cleaned.unpersist()
    spark.stop()


if __name__ == "__main__":
    main()

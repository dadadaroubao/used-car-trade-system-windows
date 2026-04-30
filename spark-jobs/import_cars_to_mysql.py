#!/usr/bin/env python3
from __future__ import annotations

import argparse
import csv
import re
from decimal import Decimal, InvalidOperation
from pathlib import Path
from typing import Any


def load_backend_config(config_path: Path) -> dict[str, object]:
    content = config_path.read_text(encoding="utf-8")
    url_match = re.search(r"url:\s*jdbc:mysql://([^:/?]+)(?::(\d+))?/([^?\s]+)", content)
    user_match = re.search(r"username:\s*(\S+)", content)
    password_match = re.search(r"password:\s*(\S+)", content)
    upload_dir_match = re.search(r"upload-dir:\s*(.+)", content)
    if not url_match or not user_match or not password_match:
        raise ValueError(f"无法从配置文件解析 MySQL 连接信息: {config_path}")
    return {
        "host": url_match.group(1),
        "port": int(url_match.group(2) or "3306"),
        "database": url_match.group(3),
        "user": user_match.group(1),
        "password": password_match.group(1),
        "upload_dir": upload_dir_match.group(1).strip() if upload_dir_match else "",
    }


def normalize_text(value: Any) -> str:
    if value is None:
        return ""
    return re.sub(r"\s+", " ", str(value).strip())


def clip_text(value: Any, limit: int, fallback: str = "") -> str:
    text = normalize_text(value) or fallback
    return text[:limit]


def parse_int(value: Any) -> int | None:
    text = normalize_text(value)
    if not text:
        return None
    try:
        return int(float(text))
    except ValueError:
        return None


def parse_decimal(value: Any) -> Decimal | None:
    text = normalize_text(value)
    if not text:
        return None
    try:
        return Decimal(text)
    except InvalidOperation:
        return None


def map_fuel_type(value: Any) -> str:
    text = normalize_text(value)
    mapping = {
        "1": "汽油",
        "2": "纯电",
        "3": "混动",
        "汽油": "汽油",
        "燃油": "汽油",
        "纯电": "纯电",
        "电动": "纯电",
        "混动": "混动",
        "插电混动": "混动",
        "油电混合": "混动",
    }
    if not text:
        return "未知"
    for key, mapped in mapping.items():
        if text == key or key in text:
            return mapped
    return clip_text(text, 20, "未知")


def map_gearbox(value: Any) -> str:
    text = normalize_text(value)
    if not text:
        return "未标注"
    lowered = text.lower()
    if "自动" in text or "cvt" in lowered or "dct" in lowered or lowered == "at":
        return "自动"
    if "手动" in text or lowered == "mt":
        return "手动"
    if "单速" in text:
        return "单速"
    return clip_text(text, 20, "未标注")


def resolve_cover_image_path(raw_value: str, upload_dir: Path | None) -> str:
    raw_text = normalize_text(raw_value)
    if not raw_text:
        return "/uploads/demo-ev.svg"
    if raw_text.startswith("/uploads/"):
        return raw_text

    raw_path = Path(raw_text)
    if upload_dir and raw_path.is_absolute():
        try:
            relative = raw_path.resolve().relative_to(upload_dir.resolve())
            return "/uploads/" + relative.as_posix()
        except ValueError:
            pass

    if raw_path.suffix:
        return "/uploads/" + raw_path.name
    return clip_text(raw_text, 255, "/uploads/demo-ev.svg")


def build_description(row: dict[str, str]) -> str:
    description = normalize_text(row.get("description"))
    title = normalize_text(row.get("title"))
    source_file = normalize_text(row.get("source_file"))
    source_city_code = normalize_text(row.get("source_city_code"))
    base = description or title or "Spark ETL 导入车源"
    trace = f"来源文件: {source_file or 'unknown'}"
    if source_city_code:
        trace += f"; 城市代码: {source_city_code}"
    if trace not in base:
        base = f"{base}\n\n{trace}"
    return base


def load_rows(csv_path: Path) -> list[dict[str, str]]:
    with csv_path.open("r", encoding="utf-8-sig", newline="") as handle:
        reader = csv.DictReader(handle)
        return [dict(row) for row in reader]


def main() -> None:
    parser = argparse.ArgumentParser(description="将 vehicles_cleaned.csv 导入 MySQL car 表")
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
    parser.add_argument("--seller-id", type=int, default=2, help="默认卖家用户 ID，默认 2")
    parser.add_argument("--status", default="ON_SALE", help="导入后车辆状态，默认 ON_SALE")
    parser.add_argument("--contact-phone", default="", help="默认联系电话，留空则取卖家手机号")
    parser.add_argument(
        "--default-cover-image",
        default=str(script_dir.parent / "used-car-trade-system" / "backend" / "uploads" / "demo-ev.svg"),
        help="默认封面图本地路径或 /uploads/ 访问路径",
    )
    parser.add_argument("--max-rows", type=int, default=None, help="最多导入多少行，默认全部")
    parser.add_argument("--dry-run", action="store_true", help="仅预演，不写入数据库")
    args = parser.parse_args()

    input_path = Path(args.input).resolve()
    db_config_path = Path(args.db_config).resolve()
    config = load_backend_config(db_config_path)
    overrides = {
        "host": args.mysql_host,
        "port": args.mysql_port,
        "database": args.mysql_database,
        "user": args.mysql_user,
        "password": args.mysql_password,
    }
    for key, value in overrides.items():
        if value is not None:
            config[key] = value

    upload_dir_text = normalize_text(config.get("upload_dir"))
    upload_dir = Path(upload_dir_text) if upload_dir_text else None
    default_cover_image = resolve_cover_image_path(args.default_cover_image, upload_dir)

    rows = load_rows(input_path)
    if args.max_rows is not None:
        rows = rows[: max(0, args.max_rows)]
    if not rows:
        raise SystemExit(f"输入文件没有可导入数据: {input_path}")

    import pymysql

    connection = pymysql.connect(
        host=str(config["host"]),
        port=int(config["port"]),
        user=str(config["user"]),
        password=str(config["password"]),
        database=str(config["database"]),
        charset="utf8mb4",
        autocommit=False,
    )

    inserted_count = 0
    skipped_missing_count = 0
    skipped_duplicate_count = 0
    inserted_image_count = 0

    try:
        with connection.cursor() as cursor:
            cursor.execute("SELECT id, phone FROM user WHERE id = %s", (args.seller_id,))
            seller_row = cursor.fetchone()
            if seller_row is None:
                raise ValueError(f"seller_id={args.seller_id} 在 user 表中不存在")
            seller_phone = normalize_text(args.contact_phone) or normalize_text(seller_row[1])

            cursor.execute(
                "SELECT title, reg_year, mileage, price FROM car WHERE seller_id = %s",
                (args.seller_id,),
            )
            existing_keys = {
                (normalize_text(title), int(reg_year), int(mileage), str(price))
                for title, reg_year, mileage, price in cursor.fetchall()
            }

            for row in rows:
                reg_year = parse_int(row.get("reg_year"))
                mileage = parse_int(row.get("mileage"))
                price = parse_decimal(row.get("price"))
                if reg_year is None or mileage is None or price is None:
                    skipped_missing_count += 1
                    continue

                title = clip_text(row.get("title"), 100, fallback="导入车源")
                brand = clip_text(row.get("brand"), 50, fallback="未知品牌")
                model = clip_text(row.get("model"), 80, fallback=brand)
                gearbox = clip_text(map_gearbox(row.get("gearbox")), 20, fallback="未标注")
                fuel_type = clip_text(map_fuel_type(row.get("fuel_type")), 20, fallback="未知")
                city = clip_text(row.get("city"), 30, fallback="未知城市")
                color = clip_text(row.get("color"), 30, fallback="未标注")
                description = build_description(row)
                condition_info = clip_text(
                    f"Spark ETL 导入; 来源: {normalize_text(row.get('source_file')) or 'unknown'}",
                    255,
                    fallback="Spark ETL 导入",
                )
                cover_image = resolve_cover_image_path(args.default_cover_image, upload_dir) or default_cover_image

                dedupe_key = (title, reg_year, mileage, str(price))
                if dedupe_key in existing_keys:
                    skipped_duplicate_count += 1
                    continue

                if args.dry_run:
                    inserted_count += 1
                    existing_keys.add(dedupe_key)
                    continue

                cursor.execute(
                    """
                    INSERT INTO car
                    (seller_id, title, brand, model, reg_year, mileage, price, gearbox, fuel_type, city, color,
                     description, condition_info, contact_phone, status, cover_image)
                    VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
                    """,
                    (
                        args.seller_id,
                        title,
                        brand,
                        model,
                        reg_year,
                        mileage,
                        price,
                        gearbox,
                        fuel_type,
                        city,
                        color,
                        description,
                        condition_info,
                        clip_text(seller_phone, 20),
                        args.status,
                        cover_image,
                    ),
                )
                car_id = cursor.lastrowid
                cursor.execute(
                    """
                    INSERT INTO car_image (car_id, image_url, sort_order)
                    VALUES (%s, %s, %s)
                    """,
                    (car_id, cover_image, 1),
                )
                inserted_count += 1
                inserted_image_count += 1
                existing_keys.add(dedupe_key)

        if args.dry_run:
            connection.rollback()
        else:
            connection.commit()
    finally:
        connection.close()

    mode = "DRY_RUN" if args.dry_run else "COMMIT"
    print(
        f"[car-import] mode={mode} input={input_path} "
        f"inserted={inserted_count} inserted_images={inserted_image_count} "
        f"skipped_missing={skipped_missing_count} skipped_duplicate={skipped_duplicate_count} "
        f"seller_id={args.seller_id} status={args.status} cover_image={default_cover_image}"
    )


if __name__ == "__main__":
    main()

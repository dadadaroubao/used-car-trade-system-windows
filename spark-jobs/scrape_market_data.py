#!/usr/bin/env python3
from __future__ import annotations

import argparse
import csv
import json
import re
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from datetime import datetime
from decimal import Decimal, InvalidOperation
from pathlib import Path
from typing import Any
from urllib.parse import urlparse

from bs4 import BeautifulSoup


EXPORT_COLUMNS = [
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
]

COMMON_BRANDS = sorted(
    [
        "上汽大通MAXUS", "北京汽车制造厂", "东风风行", "东风本田", "广汽本田", "广汽丰田", "一汽大众",
        "上汽大众", "上汽奥迪", "奇瑞新能源", "江铃集团新能源", "百智新能源", "岚图汽车", "吉利汽车",
        "哪吒汽车", "五菱汽车", "长安欧尚", "雷克萨斯", "保时捷", "特斯拉", "比亚迪", "奔驰",
        "宝马", "奥迪", "大众", "丰田", "本田", "日产", "别克", "现代", "起亚", "福特",
        "马自达", "沃尔沃", "奇瑞", "吉利", "红旗", "雪佛兰", "斯柯达", "路虎", "小鹏", "理想",
        "蔚来", "零跑", "腾势", "问界", "深蓝", "领克", "哈弗", "长安", "五菱", "宝骏",
        "方程豹", "创维汽车", "埃安", "ARCFOX", "AION", "iCAR", "firefly萤火虫", "firefly",
        "乐道", "小虎EV", "哪吒", "BAW北汽制造",
    ],
    key=len,
    reverse=True,
)

PRICE_PATTERN = re.compile(r"(\d+(?:\.\d+)?)\s*(万|w|元)", flags=re.IGNORECASE)
MILEAGE_PATTERN = re.compile(r"(\d+(?:\.\d+)?)\s*(万)?\s*公里", flags=re.IGNORECASE)
YEAR_MILEAGE_CITY_PATTERN = re.compile(
    r"((?:19|20)\d{2})\s*年?\s*[|｜/]\s*(\d+(?:\.\d+)?)\s*(万)?\s*公里\s*[|｜/]\s*([\u4e00-\u9fff]{2,12})"
)


def normalize_text(value: Any) -> str | None:
    if value is None:
        return None
    text = str(value).strip().replace("\u3000", " ")
    text = re.sub(r"\s+", " ", text)
    return text or None


def parse_decimal_text(value: Any) -> Decimal | None:
    text = normalize_text(value)
    if not text:
        return None
    matched = re.search(r"-?\d+(?:\.\d+)?", text.replace(",", ""))
    if not matched:
        return None
    try:
        amount = Decimal(matched.group())
    except InvalidOperation:
        return None
    if "万" in text or re.search(r"\bw\b", text.lower()):
        amount *= Decimal("10000")
    return amount


def extract_year(value: Any) -> int | None:
    text = normalize_text(value)
    if not text:
        return None
    matched = re.search(r"(19|20)\d{2}", text)
    return int(matched.group()) if matched else None


def extract_mileage(value: Any) -> int | None:
    text = normalize_text(value)
    if not text:
        return None
    matched = MILEAGE_PATTERN.search(text)
    if not matched:
        return None
    amount = Decimal(matched.group(1))
    if matched.group(2):
        amount *= Decimal("10000")
    return int(amount)


def extract_price(value: Any) -> float | None:
    text = normalize_text(value)
    if not text:
        return None
    for matched in PRICE_PATTERN.finditer(text):
        suffix = text[matched.end(): matched.end() + 4]
        if "公里" in suffix:
            continue
        amount = Decimal(matched.group(1))
        unit = matched.group(2).lower()
        if unit in ("万", "w"):
            amount *= Decimal("10000")
        return round(float(amount), 2)
    return None


def looks_like_block_page(html: str) -> bool:
    lowered = html.lower()
    title_markers = (
        "<title>验证",
        "<title>安全验证",
        "请完成安全验证",
        "请输入验证码",
        "滑动验证",
    )
    return any(marker in html for marker in title_markers) and any(
        token in lowered for token in ("captcha", "tcaptcha", "turing.captcha")
    )


def try_json_load(value: str) -> Any:
    text = normalize_text(value)
    if not text:
        return None
    try:
        return json.loads(text)
    except json.JSONDecodeError:
        return None


def split_brand_model(title: str | None) -> tuple[str | None, str | None]:
    clean_title = normalize_text(title)
    if not clean_title:
        return None, None

    title_without_suffix = re.sub(r"\s*二手车$", "", clean_title).strip()
    year_match = re.search(r"(?:19|20)\d{2}款", title_without_suffix)
    prefix = title_without_suffix[:year_match.start()].strip() if year_match else title_without_suffix

    for brand in COMMON_BRANDS:
        if prefix.startswith(brand):
            model = prefix[len(brand):].strip()
            return brand, model or None

    parts = prefix.split(maxsplit=1)
    if len(parts) == 2:
        return parts[0], parts[1]
    return prefix, None


def choose_title(text: str, href: str) -> str | None:
    lines = [line.strip() for line in re.split(r"[\r\n]+", text) if line.strip()]
    blacklist = ("http", ".com", "首付", "降价", "咨询", "预约", "对比", "高保值", "已砍", "已检测")

    for line in lines:
        clean = normalize_text(line)
        if not clean or len(clean) < 4:
            continue
        if any(token in clean for token in blacklist):
            continue
        if "二手车" in clean or re.search(r"(?:19|20)\d{2}款", clean):
            return clean

    for line in lines:
        clean = normalize_text(line)
        if clean and "公里" not in clean and len(clean) >= 4 and not extract_price(clean):
            return clean

    return normalize_text(text[:120]) or normalize_text(href)


def parse_card_text(text: str) -> dict[str, Any]:
    lines = [line.strip() for line in re.split(r"[\r\n]+", text) if line.strip()]
    merged = " ".join(lines)
    year = None
    mileage = None
    price = None
    city = None

    for line in lines:
        clean = normalize_text(line)
        if not clean:
            continue

        matched = YEAR_MILEAGE_CITY_PATTERN.search(clean)
        if matched:
            year = int(matched.group(1))
            mileage_amount = Decimal(matched.group(2))
            if matched.group(3):
                mileage_amount *= Decimal("10000")
            mileage = int(mileage_amount)
            city = normalize_text(matched.group(4))
            continue

        if year is None and re.search(r"(?:19|20)\d{2}\s*年", clean):
            year = extract_year(clean)
        if mileage is None and "公里" in clean:
            mileage = extract_mileage(clean)
        if price is None and "公里" not in clean:
            price = extract_price(clean)
        if city is None and "公里" in clean:
            parts = [part.strip() for part in re.split(r"[|｜/]", clean) if part.strip()]
            if parts:
                candidate_city = normalize_text(parts[-1])
                if candidate_city and re.fullmatch(r"[\u4e00-\u9fff]{2,12}", candidate_city):
                    city = candidate_city

    if year is None:
        year = extract_year(merged)
    if mileage is None and "公里" in merged:
        mileage = extract_mileage(merged)
    if price is None:
        price = extract_price(merged)
    if city is None:
        matched = re.search(r"公里\s*[|｜/]\s*([\u4e00-\u9fff]{2,12})", merged)
        if matched:
            city = normalize_text(matched.group(1))

    return {
        "reg_year": year,
        "mileage": mileage,
        "price": price,
        "city": city,
        "description": merged[:500] if merged else None,
    }


def extract_listing_id(detail_url: str | None, title: str | None) -> str:
    if detail_url:
        matched = re.search(r"/car-detail/([^/?#]+)", detail_url)
        if matched:
            return matched.group(1)
    return re.sub(r"\W+", "", title or "") or str(int(time.time() * 1000))


def build_record(
    source: dict[str, Any],
    title: str,
    detail_url: str | None,
    text: str,
    cover_image_url: str | None = None,
) -> dict[str, Any]:
    parsed = parse_card_text(text)
    brand, model = split_brand_model(title)
    return {
        "source_name": source["name"],
        "source_listing_id": extract_listing_id(detail_url, title),
        "title": title,
        "brand": brand or "",
        "model": model or "",
        "reg_year": parsed["reg_year"],
        "mileage": parsed["mileage"],
        "price": parsed["price"],
        "gearbox": "",
        "fuel_type": source.get("fuel_type"),
        "city": parsed["city"] or source.get("city", ""),
        "color": "",
        "detail_url": detail_url or "",
        "cover_image_url": cover_image_url or "",
        "description": parsed["description"] or title,
    }


def export_csv(records: list[dict[str, Any]], output_path: Path) -> int:
    output_path.parent.mkdir(parents=True, exist_ok=True)
    with output_path.open("w", encoding="utf-8", newline="") as fp:
        writer = csv.DictWriter(fp, fieldnames=EXPORT_COLUMNS)
        writer.writeheader()
        for record in records:
            writer.writerow({key: record.get(key, "") for key in EXPORT_COLUMNS})
    return len(records)


def resolve_config_path(path_value: str | None, config_dir: Path) -> Path | None:
    if not path_value:
        return None
    path = Path(path_value)
    if not path.is_absolute():
        path = config_dir / path
    return path.resolve()


def parse_cookie_header(cookie_header: str | None) -> list[dict[str, str]]:
    if not cookie_header:
        return []
    header = cookie_header.strip()
    if header.lower().startswith("cookie:"):
        header = header[7:].strip()
    header = header.replace("\r", ";").replace("\n", ";")
    cookies: list[dict[str, str]] = []
    for part in header.split(";"):
        name, separator, value = part.strip().partition("=")
        if not separator or not name.strip():
            continue
        cookies.append({"name": name.strip(), "value": value.strip()})
    return cookies


def load_cookie_entries(
    source: dict[str, Any],
    args: argparse.Namespace,
    config_dir: Path,
    browser_conf: dict[str, Any],
) -> list[dict[str, Any]]:
    cookie_header = args.cookie_header or source.get("cookie_header") or browser_conf.get("cookie_header")
    if cookie_header:
        return parse_cookie_header(cookie_header)

    cookie_file = args.cookie_file or source.get("cookie_file") or browser_conf.get("cookie_file")
    if isinstance(cookie_file, str) and "=" in cookie_file and (";" in cookie_file or cookie_file.lower().startswith("cookie:")):
        return parse_cookie_header(cookie_file)

    cookie_path = resolve_config_path(cookie_file, config_dir)
    if not cookie_path or not cookie_path.exists():
        return []

    raw_text = cookie_path.read_text(encoding="utf-8").strip()
    if not raw_text:
        return []
    try:
        payload = json.loads(raw_text)
    except json.JSONDecodeError:
        return parse_cookie_header(raw_text)
    if isinstance(payload, dict):
        payload = payload.get("cookies", [])
    if not isinstance(payload, list):
        return []
    return [cookie for cookie in payload if isinstance(cookie, dict)]


def build_browser(user_agent: str):
    from selenium import webdriver
    from selenium.webdriver.chrome.options import Options

    options = Options()
    options.add_argument("--headless=new")
    options.add_argument("--disable-gpu")
    options.add_argument("--no-sandbox")
    options.add_argument("--disable-blink-features=AutomationControlled")
    options.add_argument("--window-size=1440,2600")
    options.add_argument(f"user-agent={user_agent}")
    return webdriver.Chrome(options=options)


def inject_cookies(
    driver: Any,
    source: dict[str, Any],
    args: argparse.Namespace,
    config_dir: Path,
    browser_conf: dict[str, Any],
) -> int:
    cookies = load_cookie_entries(source, args, config_dir, browser_conf)
    if not cookies:
        return 0

    parsed = urlparse(source["url"])
    cookie_origin = source.get("cookie_origin") or browser_conf.get("cookie_origin") or f"{parsed.scheme}://{parsed.netloc}/"
    driver.get(cookie_origin)
    default_domain = parsed.hostname or ""
    injected = 0

    for cookie in cookies:
        name = normalize_text(cookie.get("name"))
        value = cookie.get("value")
        if not name or value is None:
            continue
        normalized = {
            "name": name,
            "value": str(value),
            "domain": normalize_text(cookie.get("domain")) or default_domain,
            "path": normalize_text(cookie.get("path")) or "/",
        }
        if isinstance(cookie.get("secure"), bool):
            normalized["secure"] = cookie["secure"]
        if isinstance(cookie.get("httpOnly"), bool):
            normalized["httpOnly"] = cookie["httpOnly"]
        expiry = cookie.get("expiry", cookie.get("expirationDate"))
        if expiry not in (None, ""):
            try:
                normalized["expiry"] = int(float(expiry))
            except (TypeError, ValueError):
                pass
        try:
            driver.add_cookie(normalized)
            injected += 1
        except Exception:
            continue

    return injected


def get_page_state(driver: Any) -> dict[str, Any]:
    return driver.execute_script(
        """
        const hrefs = Array.from(document.querySelectorAll("a[href*='/car-detail/']")).slice(0, 8).map((node) => node.href || "");
        const activePage = Array.from(document.querySelectorAll("a,button,span,li"))
          .map((node) => ({ text: (node.textContent || "").trim(), cls: (node.className || "").toString() }))
          .find((item) => /^\\d+$/.test(item.text) && /active|current|selected/.test(item.cls.toLowerCase()));
        return {
          url: window.location.href,
          href_signature: hrefs.join("|"),
          first_href: hrefs[0] || "",
          active_page: activePage ? activePage.text : ""
        };
        """
    )


def click_next_page(driver: Any) -> bool:
    return bool(driver.execute_script(
        """
        const disabled = (node) => {
          if (!node) return true;
          if (node.disabled) return true;
          const ariaDisabled = (node.getAttribute("aria-disabled") || "").toLowerCase();
          if (ariaDisabled === "true") return true;
          const classes = (node.className || "").toString().toLowerCase();
          return classes.includes("disabled");
        };

        let target = Array.from(document.querySelectorAll("a,button,[role='button']")).find((node) => {
          const text = ((node.innerText || node.textContent || "") + " " + (node.getAttribute("aria-label") || "")).trim();
          return /下一页|下页|next/i.test(text);
        });

        if (!target) {
          const nextImage = Array.from(document.querySelectorAll("img")).find((img) => {
            const alt = (img.alt || "").trim().toLowerCase();
            return alt === "next" || alt === "下一页";
          });
          if (nextImage) {
            target = nextImage.closest("a,button,[role='button'],li,div");
          }
        }

        if (!target || disabled(target)) return false;
        target.scrollIntoView({ block: "center" });
        target.click();
        return true;
        """
    ))


def wait_for_next_page(driver: Any, previous_state: dict[str, Any], timeout_seconds: float, settle_seconds: float) -> bool:
    deadline = time.time() + timeout_seconds
    while time.time() < deadline:
        state = get_page_state(driver)
        if state["url"] != previous_state["url"]:
            time.sleep(settle_seconds)
            return True
        if state["active_page"] and state["active_page"] != previous_state["active_page"]:
            time.sleep(settle_seconds)
            return True
        if state["href_signature"] and state["href_signature"] != previous_state["href_signature"]:
            time.sleep(settle_seconds)
            return True
        time.sleep(0.5)
    return False


def extract_ldjson_records(page_html: str, source: dict[str, Any]) -> list[dict[str, Any]]:
    soup = BeautifulSoup(page_html, "html.parser")
    records: list[dict[str, Any]] = []
    for script in soup.find_all("script", attrs={"type": "application/ld+json"}):
        payload = try_json_load(script.get_text(strip=False))
        if not isinstance(payload, dict):
            continue
        graph = payload.get("@graph")
        if not isinstance(graph, list):
            continue
        for node in graph:
            if not isinstance(node, dict) or node.get("@type") != "ItemList":
                continue
            items = node.get("itemListElement")
            if not isinstance(items, list):
                continue
            for item in items:
                if not isinstance(item, dict):
                    continue
                title = normalize_text(item.get("name"))
                detail_url = normalize_text(item.get("url"))
                if not title and not detail_url:
                    continue
                records.append(build_record(
                    source=source,
                    title=title or detail_url or "",
                    detail_url=detail_url,
                    text=title or detail_url or "",
                    cover_image_url=normalize_text(item.get("image")),
                ))
    return records


def enrich_from_dom(driver: Any, source: dict[str, Any], existing_records: dict[str, dict[str, Any]]) -> None:
    candidates = driver.execute_script(
        """
        const anchors = Array.from(document.querySelectorAll("a[href*='/car-detail/']"));
        const results = [];
        const seen = new Set();

        const collectText = (node) => (node?.innerText || node?.textContent || "").replace(/\\s+/g, " ").trim();
        const looksLikeCard = (text) => /(?:19|20)\\d{2}款/.test(text) && /(万|元|公里)/.test(text);

        const pickCard = (anchor) => {
          let node = anchor;
          for (let depth = 0; depth < 7 && node; depth += 1) {
            const text = collectText(node);
            if (text.length >= 12 && looksLikeCard(text)) {
              return node;
            }
            node = node.parentElement;
          }
          node = anchor.parentElement;
          while (node) {
            const text = collectText(node);
            if (text.length >= 12 && /(万|元|公里)/.test(text)) {
              return node;
            }
            node = node.parentElement;
          }
          return anchor;
        };

        for (const anchor of anchors) {
          const href = anchor.href || "";
          if (!href || seen.has(href)) continue;
          seen.add(href);
          const titleText = collectText(anchor);
          const card = pickCard(anchor);
          const cardText = collectText(card);
          results.push({ href, text: cardText || titleText, titleText, cardText });
        }
        return results.slice(0, 800);
        """
    )

    for candidate in candidates:
        href = normalize_text(candidate.get("href")) or ""
        text = normalize_text(candidate.get("text")) or href
        title_text = normalize_text(candidate.get("titleText"))
        title = choose_title(title_text or text, href)
        if not title:
            continue
        record = build_record(source=source, title=title, detail_url=href, text=text)
        key = record["detail_url"] or record["source_listing_id"]
        current = existing_records.get(key)
        if current is None:
            existing_records[key] = record
            continue
        for field in ("title", "brand", "model", "reg_year", "mileage", "price", "city", "description"):
            if current.get(field) in (None, "") and record.get(field) not in (None, ""):
                current[field] = record[field]


def scrape_source(
    source: dict[str, Any],
    args: argparse.Namespace,
    config_dir: Path,
    browser_conf: dict[str, Any],
    user_agent: str,
    attempt_no: int = 1,
) -> list[dict[str, Any]]:
    driver = build_browser(user_agent)
    render_wait_seconds = float(source.get("render_wait_seconds", 6))
    scroll_times = int(source.get("scroll_times", 2))
    scroll_pause_seconds = float(source.get("scroll_pause_seconds", 1.5))
    next_page_wait_seconds = float(source.get("next_page_wait_seconds", 3))
    next_page_timeout_seconds = float(source.get("next_page_timeout_seconds", 45))
    max_pages = max(1, int(source.get("max_pages", 1)))
    debug_dir = Path(args.output_dir).resolve().parent / "output"
    debug_dir.mkdir(parents=True, exist_ok=True)
    records_by_key: dict[str, dict[str, Any]] = {}
    last_page_html = ""

    try:
        injected = inject_cookies(driver, source, args, config_dir, browser_conf)
        if injected:
            print(f"[cookie] {source['name']} injected {injected} cookies")

        driver.get(source["url"])
        for page_no in range(1, max_pages + 1):
            time.sleep(render_wait_seconds)
            for _ in range(scroll_times):
                driver.execute_script("window.scrollTo(0, document.body.scrollHeight);")
                time.sleep(scroll_pause_seconds)

            last_page_html = driver.page_source
            if looks_like_block_page(last_page_html):
                debug_path = debug_dir / f"{source['name']}_attempt{attempt_no}_debug.html"
                debug_path.write_text(last_page_html, encoding="utf-8")
                print(
                    f"[guazi-blocked] {source['name']} attempt={attempt_no} "
                    f"page={page_no} blocked_by_captcha debug_html={debug_path}"
                )
                break

            page_added = 0
            for record in extract_ldjson_records(last_page_html, source):
                key = record["detail_url"] or record["source_listing_id"]
                if key not in records_by_key:
                    records_by_key[key] = record
                    page_added += 1

            before_count = len(records_by_key)
            enrich_from_dom(driver, source, records_by_key)
            page_added += max(0, len(records_by_key) - before_count)
            print(
                f"[guazi-page] {source['name']} attempt={attempt_no} "
                f"page={page_no} added={page_added} total={len(records_by_key)}"
            )

            if page_no >= max_pages:
                print(f"[guazi-stop] {source['name']} attempt={attempt_no} reached max_pages={max_pages}")
                break

            previous_state = get_page_state(driver)
            if not click_next_page(driver):
                print(f"[guazi-stop] {source['name']} attempt={attempt_no} page={page_no} next_page_unavailable")
                break
            if not wait_for_next_page(driver, previous_state, next_page_timeout_seconds, next_page_wait_seconds):
                print(f"[guazi-stop] {source['name']} attempt={attempt_no} page={page_no} next_page_wait_timeout")
                break
    finally:
        driver.quit()

    if not records_by_key and last_page_html:
        debug_path = debug_dir / f"{source['name']}_attempt{attempt_no}_debug.html"
        debug_path.write_text(last_page_html, encoding="utf-8")
        print(f"[guazi-debug] {source['name']} attempt={attempt_no} debug_html={debug_path}")

    records = list(records_by_key.values())
    limit = args.limit
    return records[:limit] if limit is not None else records


def scrape_source_with_retry(
    source: dict[str, Any],
    args: argparse.Namespace,
    config_dir: Path,
    browser_conf: dict[str, Any],
    user_agent: str,
) -> list[dict[str, Any]]:
    max_attempts = max(1, int(args.retry_count) + 1)
    retry_delay_seconds = max(0.0, float(args.retry_delay_seconds))
    last_error: Exception | None = None

    for attempt_no in range(1, max_attempts + 1):
        try:
            records = scrape_source(
                source=source,
                args=args,
                config_dir=config_dir,
                browser_conf=browser_conf,
                user_agent=user_agent,
                attempt_no=attempt_no,
            )
            if records:
                if attempt_no > 1:
                    print(
                        f"[guazi-retry-success] {source['name']} "
                        f"attempt={attempt_no} records={len(records)}"
                    )
                return records

            last_error = RuntimeError("no records scraped")
            print(
                f"[guazi-retry] {source['name']} attempt={attempt_no} "
                f"result=empty retry_left={max_attempts - attempt_no}"
            )
        except Exception as exc:
            last_error = exc
            print(
                f"[guazi-retry] {source['name']} attempt={attempt_no} "
                f"result=error error={exc!r} retry_left={max_attempts - attempt_no}"
            )

        if attempt_no < max_attempts and retry_delay_seconds > 0:
            time.sleep(retry_delay_seconds)

    if last_error is not None:
        raise RuntimeError(
            f"{source['name']} failed after {max_attempts} attempts: {last_error}"
        ) from last_error
    raise RuntimeError(f"{source['name']} failed after {max_attempts} attempts")


def load_config(path: Path) -> dict[str, Any]:
    with path.open("r", encoding="utf-8") as fp:
        return json.load(fp)


def main() -> None:
    parser = argparse.ArgumentParser(description="Scrape Guazi used-car listings into CSV files")
    script_dir = Path(__file__).resolve().parent
    parser.add_argument("--config", default=str(script_dir / "scraper_config.guazi.json"))
    parser.add_argument("--output-dir", default=str(script_dir / "data" / "sources"))
    parser.add_argument("--cookie-file", default=None, help="Optional cookie file path")
    parser.add_argument("--cookie-header", default=None, help="Optional raw Cookie header text")
    parser.add_argument("--dry-run", action="store_true")
    parser.add_argument("--limit", type=int, default=None, help="Max records per source")
    parser.add_argument("--workers", type=int, default=1, help="Number of parallel source workers; 1 means single-threaded")
    parser.add_argument("--retry-count", type=int, default=2, help="失败后额外重试次数，默认 2")
    parser.add_argument("--retry-delay-seconds", type=float, default=3.0, help="每次重试前等待秒数，默认 3")
    args = parser.parse_args()

    config_path = Path(args.config).resolve()
    config_dir = config_path.parent
    config = load_config(config_path)
    browser_conf = config.get("browser", {})
    user_agent = config.get("requests", {}).get(
        "headers",
        {},
    ).get(
        "User-Agent",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0 Safari/537.36",
    )

    workers = max(1, int(args.workers))
    run_timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
    source_output_dir = Path(args.output_dir).resolve()
    source_output_dir.mkdir(parents=True, exist_ok=True)
    enabled_sources = [source for source in config.get("sources", []) if source.get("enabled", False)]

    print(
        f"[scrape-start] sources={len(enabled_sources)} workers={workers} "
        f"dry_run={args.dry_run} output_dir={source_output_dir} retry_count={args.retry_count}"
    )

    for source in enabled_sources:
        if source.get("type") != "guazi_usedcar":
            raise ValueError(f"Unsupported source type: {source.get('type')}")

    with ThreadPoolExecutor(max_workers=workers) as executor:
        futures = {
            executor.submit(scrape_source_with_retry, source, args, config_dir, browser_conf, user_agent): source
            for source in enabled_sources
        }
        failed_sources: list[str] = []
        for future in as_completed(futures):
            source = futures[future]
            try:
                records = future.result()
            except Exception as exc:
                failed_sources.append(source["name"])
                print(f"[scrape-failed] {source['name']} error={exc}")
                continue

            print(f"[scrape] {source['name']}: normalized {len(records)} records")

            if args.dry_run:
                print(f"[dry-run] {source['name']} skip_export output_dir={source_output_dir}")
                continue

            source_csv_path = source_output_dir / f"{source['name']}_{run_timestamp}.csv"
            export_csv(records, source_csv_path)
            print(f"[export-source] wrote {len(records)} rows to {source_csv_path}")

    if failed_sources:
        print(f"[scrape-summary] failed_sources={','.join(failed_sources)}")

    if not args.dry_run:
        source_files = list(source_output_dir.glob(f"*_{run_timestamp}.csv"))
        if not source_files:
            raise SystemExit("No records were scraped.")


if __name__ == "__main__":
    main()

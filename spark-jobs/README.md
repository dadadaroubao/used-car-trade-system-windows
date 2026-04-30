# spark-jobs 说明文档

## 1. 目录用途

`spark-jobs` 目录用于处理二手车数据，覆盖以下几个阶段：

1. 抓取瓜子二手车页面数据。
2. 对抓取结果做 ETL 清洗。
3. 将清洗后的车源导入 MySQL `car` 表和 `car_image` 表。
4. 基于清洗结果构建统计分析数据。
5. 基于清洗结果训练价格预测模型，并输出预测结果。

## 2. 核心脚本说明

- `scrape_market_data.py`
  作用：抓取瓜子二手车列表页，输出原始 CSV。
- `etl_clean.py`
  作用：清洗原始 CSV，修正价格、里程、品牌、车型等字段，输出标准化数据。
- `import_cars_to_mysql.py`
  作用：将 `vehicles_cleaned.csv` 导入 MySQL `car` 和 `car_image`，用于车源大厅展示。
- `build_analytics.py`
  作用：读取清洗后的数据，生成统计分析结果，并可写入 MySQL。
- `train_price_model.py`
  作用：直接基于 `vehicles_cleaned.csv` 训练价格预测模型，输出预测 CSV，并写入 MySQL `price_prediction` 表。
- `scraper_config.guazi.json`
  作用：配置瓜子采集源。
- `requirements.txt`
  作用：Python 依赖清单。

## 3. 目录结构

```text
spark-jobs/
├─ README.md
├─ requirements.txt
├─ scraper_config.guazi.json
├─ scrape_market_data.py
├─ etl_clean.py
├─ import_cars_to_mysql.py
├─ build_analytics.py
├─ train_price_model.py
├─ data/
│  ├─ sources/
│  ├─ etl/
│  └─ output/
├─ models/
└─ output/
```

## 4. 环境要求

### 4.1 Python

建议使用 `Python 3.11` 或更高版本。

### 4.2 Java

`etl_clean.py`、`build_analytics.py`、`train_price_model.py` 依赖 Spark，建议使用 `Java 17`。

PowerShell 示例：

```powershell
$env:JAVA_HOME='D:\java\jdk-17'
$env:Path='D:\java\jdk-17\bin;' + $env:Path
java -version
```

### 4.3 浏览器环境

`scrape_market_data.py` 使用 `Selenium + Chrome`，需要本机可以正常启动 Chrome，并确保 Selenium 能找到匹配版本的驱动。

## 5. 安装依赖

建议先创建虚拟环境：

```powershell
cd D:\code\partTime\used-car-trade-system-windows\spark-jobs
python -m venv venv
.\venv\Scripts\activate
pip install -r .\requirements.txt
```

当前依赖包括：

- `beautifulsoup4`
- `selenium`
- `numpy`
- `pyspark`
- `pymysql`

说明：

- `train_price_model.py` 通过 `pyspark.ml` 依赖 `numpy`。
- 如果出现 `ModuleNotFoundError: No module named 'numpy'`，重新执行 `pip install -r .\requirements.txt`。

## 6. 各脚本详细功能

### 6.1 `scrape_market_data.py`

功能：

- 打开瓜子二手车列表页。
- 根据 `scraper_config.guazi.json` 中启用的采集源抓取数据。
- 提取标题、品牌、车型、上牌年份、里程、价格、城市等字段。
- 每个采集源单独输出到 `data/sources/`。
- 单个采集源失败时默认可额外重试 2 次。

常用参数：

- `--config`：采集配置文件路径。
- `--output-dir`：原始 CSV 输出目录。
- `--cookie-file`：Cookie 文件路径。
- `--cookie-header`：直接传入 Cookie 字符串。
- `--limit`：每个采集源最多保留多少条记录。
- `--workers`：并发采集线程数。
- `--dry-run`：只执行流程，不写文件。
- `--retry-count`：失败后的额外重试次数，默认 `2`。
- `--retry-delay-seconds`：重试等待秒数，默认 `3`。

输出示例：

- `data/sources/guazi_bj_ev_20260430_145249.csv`
- `data/sources/guazi_sh_gasoline_20260430_145249.csv`

### 6.2 `etl_clean.py`

功能：

- 读取 `data/sources/*.csv`。
- 清洗品牌、车型、城市、燃油类型等字段。
- 过滤明显错误的价格和里程。
- 去重并输出标准化结果。

输出文件：

- `data/etl/vehicles_cleaned.csv`
- `data/etl/source_counts.csv`
- `data/etl/etl_summary.json`

常用参数：

- `--input-dir`：原始 CSV 目录。
- `--output-dir`：ETL 输出目录。
- `--glob`：源文件匹配规则。

### 6.3 `import_cars_to_mysql.py`

功能：

- 读取 `data/etl/vehicles_cleaned.csv`。
- 导入 MySQL `car` 表。
- 同时为每辆车写入一条 `car_image` 记录。
- 默认导入状态为 `ON_SALE`。
- 默认使用 `seller_id=2`。
- 默认封面图使用后端 `uploads` 目录中的 `demo-ev.svg`。
- 自动将本地图片路径转换为前端可访问的 `/uploads/...` 路径。
- 按 `title + reg_year + mileage + price + seller_id` 去重，避免重复导入。

默认图片：

- 本地路径：`D:\code\partTime\used-car-trade-system-windows\used-car-trade-system\backend\uploads\demo-ev.svg`
- 写入数据库后的访问路径：`/uploads/demo-ev.svg`

常用参数：

- `--input`：ETL 结果 CSV 路径。
- `--db-config`：后端 `application.yml` 路径。
- `--seller-id`：默认卖家用户 ID。
- `--status`：导入后的车辆状态，默认 `ON_SALE`。
- `--contact-phone`：默认联系电话。
- `--default-cover-image`：默认封面图路径。
- `--max-rows`：最大导入条数。
- `--dry-run`：只预演，不写数据库。

### 6.4 `build_analytics.py`

功能：

- 读取 `data/etl/vehicles_cleaned.csv`。
- 生成品牌分布、价格分桶、年份趋势、里程价格散点等统计结果。
- 默认可写入后端 MySQL 分析表。

常见写入表：

- `analytics_brand_distribution`
- `analytics_price_bucket`
- `analytics_year_trend`
- `analytics_mileage_scatter`

常用参数：

- `--skip-mysql`：只生成 Spark 统计结果，不写入 MySQL。

### 6.5 `train_price_model.py`

功能：

- 直接读取 `data/etl/vehicles_cleaned.csv`。
- 自动筛选可用于训练的有效样本。
- 对品牌、车型、变速箱、燃料类型做特征编码。
- 使用 `LinearRegression` 训练价格预测模型。
- 输出全量预测结果，并同步写入 MySQL。

当前脚本特性：

- 不再要求 Parquet 输入。
- 不再要求原始 `id` 字段。
- 会自动生成 `record_id` 作为样本标识。
- 不再生成 SQL 文件。
- 不再保存 Spark `PipelineModel` 目录。
- 预测结果改为 Python 原生写出的单个 CSV 文件。
- 这样可以避开 Windows 环境下 `HADOOP_HOME/winutils` 导致的 Spark 落盘报错。

输出文件：

- `data/models/predictions.csv`

常用参数：

- `--input`：默认 `data/etl/vehicles_cleaned.csv`
- `--output-dir`：预测结果输出目录，默认 `data/models`

## 7. 推荐运行顺序

建议按以下顺序执行：

1. 抓取原始数据。
2. 执行 ETL 清洗。
3. 导入车源到 MySQL `car` 表。
4. 生成统计分析结果。
5. 如有需要，再训练价格预测模型。

## 8. 常用运行命令

以下命令以 PowerShell 为例。

### 8.1 激活环境

```powershell
cd D:\code\partTime\used-car-trade-system-windows\spark-jobs
.\venv\Scripts\activate
$env:JAVA_HOME='D:\java\jdk-17'
$env:Path='D:\java\jdk-17\bin;' + $env:Path
```

### 8.2 试跑抓取

```powershell
python .\scrape_market_data.py `
  --config .\scraper_config.guazi.json `
  --dry-run `
  --workers 1
```

### 8.3 正式抓取

```powershell
python .\scrape_market_data.py `
  --config .\scraper_config.guazi.json `
  --workers 1
```

### 8.4 执行 ETL

```powershell
python .\etl_clean.py
```

### 8.5 导入车源到 MySQL

先预演：

```powershell
python .\import_cars_to_mysql.py --dry-run
```

正式导入：

```powershell
python .\import_cars_to_mysql.py
```

### 8.6 构建统计分析

只生成统计结果，不写 MySQL：

```powershell
python .\build_analytics.py --skip-mysql
```

写入 MySQL：

```powershell
python .\build_analytics.py
```

### 8.7 训练价格预测模型

```powershell
python .\train_price_model.py
```

如果缺少 `numpy`：

```powershell
pip install -r .\requirements.txt
```

## 9. 输入输出关系

### 9.1 抓取阶段

输入：

- `scraper_config.guazi.json`
- 浏览器 Cookie
- 瓜子列表页

输出：

- `data/sources/*.csv`

### 9.2 ETL 阶段

输入：

- `data/sources/*.csv`

输出：

- `data/etl/vehicles_cleaned.csv`
- `data/etl/source_counts.csv`
- `data/etl/etl_summary.json`

### 9.3 车源导入阶段

输入：

- `data/etl/vehicles_cleaned.csv`

输出：

- MySQL `car`
- MySQL `car_image`

### 9.4 统计分析阶段

输入：

- `data/etl/vehicles_cleaned.csv`

输出：

- MySQL 统计分析表

### 9.5 模型训练阶段

输入：

- `data/etl/vehicles_cleaned.csv`

输出：

- `data/models/predictions.csv`

## 10. 常见问题

### 10.1 Spark 启动失败，提示 Java 版本不兼容

请确认当前终端使用的是 `Java 17`，不是更低版本。

### 10.2 抓取结果里的价格和里程异常

优先检查：

1. `scrape_market_data.py` 是否正确抓到了整张车辆卡片文本。
2. `etl_clean.py` 是否把异常数字过滤掉了。

### 10.3 导入 `car` 表后前端不显示图片

请检查：

- `cover_image` 是否是 `/uploads/demo-ev.svg` 这类 Web 路径，而不是 Windows 绝对路径。
- 后端 `application.yml` 中的 `app.upload-dir` 是否指向真实的 `backend/uploads` 目录。
- 后端是否已正确映射 `/uploads/**` 静态资源。

### 10.4 `build_analytics.py` 无法写入 MySQL

请检查：

- MySQL 服务是否启动。
- `application.yml` 中数据库连接是否正确。
- 目标统计表是否已经初始化。

### 10.5 `train_price_model.py` 报 `No module named 'numpy'`

执行：

```powershell
pip install -r .\requirements.txt
```

### 10.6 `train_price_model.py` 报 `HADOOP_HOME and hadoop.home.dir are unset`

当前最新版脚本已经避免使用 Spark 的模型保存和 `write.csv()` 落盘逻辑。

如果你仍然看到这个报错，通常说明：

- 当前运行的仍是旧版脚本。
- 实际执行到的不是这个仓库中的 `spark-jobs/train_price_model.py`。

### 10.7 `train_price_model.py` 提示样本不足

请确认 `vehicles_cleaned.csv` 中至少有 2 条记录同时满足以下条件：

- `brand` 不为空
- `model` 不为空
- `reg_year` 不为空
- `mileage` 不为空
- `price` 不为空

## 11. 一条完整链路的示例命令

```powershell
python .\scrape_market_data.py --config .\scraper_config.guazi.json --workers 1
python .\etl_clean.py
python .\import_cars_to_mysql.py
python .\build_analytics.py --skip-mysql
python .\train_price_model.py
```

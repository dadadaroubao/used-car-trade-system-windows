# 基于 Spark 的二手车交易系统

这是一个适合课程设计和毕业设计演示的单机项目，包含：

- `backend`：Spring Boot 3 + Java 17 + MyBatis-Plus + JWT
- `frontend`：Vue 3 + Vite + Element Plus + ECharts
- `spark-jobs`：Spark 3.5 本地任务，负责 ETL、价格预测、统计分析和推荐
- `infra/mysql`：MySQL 初始化脚本

## 功能概览

- 用户注册、登录、JWT 鉴权
- 车辆发布、图片上传、我的车源
- 车辆编辑、收藏、咨询、购买
- 成交记录查询
- 管理员审核车辆与查看全部成交记录
- 智能分析大屏
- 价格预测接口
- Spark 任务生成推荐结果和统计快照，并回写 MySQL

## 本地启动

### 1. 启动 MySQL

在项目根目录执行：

```bash
docker compose up -d mysql
```

默认数据库配置：

- 数据库：`used_car_trade`
- 用户名：`root`
- 密码：`123456`

### 2. 启动后端

```bash
cd backend
mvn spring-boot:run
```

后端默认地址：

- `http://localhost:8080`

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端默认地址：

- `http://localhost:5173`

## 演示账号

- 管理员：`admin` / `Admin@123`
- 普通用户：`seller01` / `Admin@123`
- 普通用户：`buyer01` / `Admin@123`

## Spark 任务

首次运行 Spark 任务前，请确保：

- MySQL 已初始化
- 后端种子用户已存在

执行完整任务：

```bash
bash spark-jobs/run_all.sh
```

仅执行 Spark 任务，不回写 MySQL：

```bash
bash spark-jobs/run_all.sh --skip-load
```

任务产物位置：

- 清洗结果：`spark-jobs/output/cleaned`
- 模型指标：`spark-jobs/output/model_metrics.json`
- 分析结果：`spark-jobs/output/*.json`
- 回写 SQL：`spark-jobs/output/sql`
- 模型文件：`spark-jobs/models/price-pipeline-model`

## 目录说明

```text
backend/      后端接口、认证、业务逻辑、测试
frontend/     前端页面、路由、状态管理、图表
spark-jobs/   ETL、训练、分析、回写脚本、样例数据
infra/mysql/  MySQL 初始化脚本
```

## 已验证内容

- 后端 `mvn test` 通过
- 前端 `npm run build` 通过
- Spark `bash spark-jobs/run_all.sh --skip-load` 可用于本地验证

## 说明

- 当前版本聚焦于课程设计可运行演示，不包含支付、消息队列或集群部署
- `backend/uploads` 内置了演示图片资源，便于初始化展示
- 如需继续扩展 MongoDB、Scala Spark 或更多微服务能力，可以在当前结构上继续迭代

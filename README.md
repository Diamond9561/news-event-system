# 国际新闻事件管理系统

基于 Spring Boot 3 + MyBatis-Plus + MySQL + Vue 3 + Element Plus 的国际新闻事件管理系统，包含前台浏览端和后台管理端。项目用于课程演示，重点展示新闻、事件、信源、标签、审核、研判统计和角色权限的完整闭环。

- 前台：首页数据概览、最新新闻、高度关注事件、热门标签、新闻多维筛选、事件详情、新闻详情、注册登录、事件收藏、个人中心。
- 后台：新闻编辑、事件管理、审核发布、用户管理、信源管理、标签管理、操作日志、ECharts 研判统计和 CSV 研判简报导出。
- 认证与权限：MD5 密码摘要 + JWT + HandlerInterceptor，不使用 Spring Security、Redis 等手册外技术。

> 说明：仓库中的 `国际新闻事件管理系统-项目完成情况汇总.docx` 是阶段性汇总记录，不能代表当前代码的完整功能。当前功能、演示数据、验证方式以本 README、SQL 脚本和测试集为准。

## 技术栈

| 层次 | 技术 |
|---|---|
| 前端 | Vue 3、Vite 8、Element Plus、Pinia、Vue Router、Axios、ECharts 5 |
| 后端 | Spring Boot 3.3、MyBatis-Plus 3.5、JJWT 0.11、Bean Validation |
| 数据库 | MySQL 8.0 |
| 部署 | Docker Compose、Nginx |

## 环境要求

- JDK 17
- Maven 3.9+（项目内置 Maven Wrapper）
- MySQL 8.0
- Node.js 22.18+ 或 24.12+（见当前 `frontend/package.json` 的 `engines`）
- Docker Desktop（可选，用于容器化部署）

> 手册原技术基线写的是 Node 18.18.2，但当前前端依赖为 Vite 8、Vue Router 5、Pinia 4，需要 Node 22.18+ 或 24.12+。降级到 Node 18 需要同时降级 Vite、Vue Router、Pinia 等依赖，存在构建风险；本次未擅自降级，详见文末“前端依赖版本说明”。

## 功能概览

### 前台

- 首页数据概览：公开新闻总数、追踪中事件数、信源数量、近 7 天发布数。
- 首页高度关注事件：展示 `focus_level=high` 的事件卡片和最新进展。
- 首页热门标签：按关联新闻数量生成标签云，点击后跳转到带 `tagId` 的新闻列表。
- 新闻多维筛选：关键词、地区、标签、信源、发布时间范围、最新/最早排序，支持组合使用。
- 事件筛选：地区、状态、事件类型、关注级别。
- 事件详情：事件背景、最新进展、关联已发布新闻数、涉及信源数、持续天数、最近更新时间、信源分布和相关事件推荐。
- 新闻详情：摘要下方展示 2-3 条“要点摘录”。
- 个人中心：登录后查看账号信息、收藏事件和每个收藏事件的最新已发布新闻。

### 后台

- 新闻和事件编辑表单支持填写“要点摘录”“事件背景”“最新进展”。
- 研判统计页使用 ECharts 展示：地区分布、事件类型占比、最近 7 天发布趋势、信源可信度分布、事件关注级别分布、标签热度 Top 10。
- 保留新闻总数、事件总数、待审数量、审核通过率等关键指标卡。
- 支持“导出研判简报（CSV）”，导出内容与页面数据一致。
- 后台权限继续按角色矩阵控制，统计接口仅 ANALYST 可访问。

## 演示数据规模

`sql/seed.sql` 使用固定主键和 `ON DUPLICATE KEY UPDATE`，可重复执行。新扩充数据使用新主键区间，避免覆盖已有业务数据。

全新导入后种子数据规模：

| 数据 | 数量 | 说明 |
|---|---:|---|
| 信源 `news_source` | 12 | 官方、通讯社、媒体；可信度 high / watch / normal |
| 标签 `tag` | 15 | 主题、地区、组织 |
| 事件 `event` | 10 | 类型覆盖安全、经济、能源、科技、气候、人道主义；地区覆盖中东、欧洲、亚太、美洲、全球 |
| 新闻 `news` | 67 | 每个事件 6-7 条；状态分布见下表 |
| 新闻-标签关联 `news_tag` | 159 | 每条新闻 1-3 个标签 |
| 审核记录 `review_record` | 16 | 包含通过、驳回、下线 |
| 用户收藏 `user_favorite_event` | 4 | `user` 账号收藏 4 个事件 |
| 操作日志 `operation_log` | 17 | 覆盖 LOGIN、NEWS_SUBMIT、REVIEW_APPROVE、NEWS_PUBLISH、REVIEW_REJECT、NEWS_OFFLINE |

新闻状态分布：

| 状态 | 数量 |
|---|---:|
| published | 52 |
| pending | 4 |
| draft | 5 |
| rejected | 3 |
| offline | 3 |

其他数据特征：

- 近 7 天已发布新闻为 18 条（按执行 `seed.sql` 时的时间计算）。
- 事件关注级别：high 3 个、watch 4 个、normal 3 个；追踪中 9 个、已归档 1 个。
- 种子数据新增部分使用 `NOW() - INTERVAL n DAY`，因此每次执行时“最近 7 天”数据仍然有效，且不会出现未来时间。
- 新闻 1-12 是较早的演示数据，发布时间固定为 2024 年；新增新闻 14-68 为相对当前时间的数据。
- 新闻 1-12 的旧占位链接 `https://example.com/news/<id>` 会在重复执行时，仅当仍为占位链接时更新为信源主页定位链接。
- 为满足演示数据需要，`source_url` 采用“真实信源主页 + `#demo-news-<id>` 定位片段”的形式，例如 `https://www.reuters.com/#demo-news-2`。它用于演示数据关联和唯一性约束，不代表具体文章原文。
- 本地库如果曾手动创建测试新闻、测试用户、收藏或审核记录，`seed.sql` 不会删除这些数据；它们是课程项目本地验证产生的额外数据，不属于种子数据统计。

## 目录结构

```text
news-event-system/
├─ backend/                         # Spring Boot 3 后端
│  ├─ src/main/java/...             # Controller / Service / Mapper / Entity / DTO
│  ├─ src/main/resources/application.yml
│  ├─ src/test/                     # 后端测试
│  ├─ pom.xml
│  └─ mvnw / mvnw.cmd
├─ frontend/                        # Vue 3 + Vite 前端
│  ├─ src/api/                      # 接口封装
│  ├─ src/components/               # FrontLayout / AdminLayout
│  ├─ src/router/                   # 路由与角色守卫
│  ├─ src/stores/                   # Pinia
│  ├─ src/utils/request.js          # Axios 封装
│  └─ src/views/front|admin/        # 前端页面
├─ sql/
│  ├─ schema.sql                    # 建库建表（含事件/新闻内容字段、operation_log）
│  ├─ seed.sql                      # 可重复执行的初始化数据
│  └─ upgrade-content-fields.sql    # 已有数据库的内容字段升级脚本
├─ docs/
│  └─ screenshots/                  # README 页面截图
├─ deploy/                          # Docker / Nginx 部署配置
│  ├─ Dockerfile.backend
│  ├─ Dockerfile.frontend
│  ├─ nginx.conf
│  ├─ docker-compose.yml
│  ├─ .env.example
│  └─ README.md
├─ tests/                           # Postman/Apifox 接口测试集
│  ├─ news-event-system.postman_collection.json
│  ├─ cleanup-auto-test.sql
│  └─ README.md
├─ 国际新闻事件管理系统-开发实施手册.docx
├─ 国际新闻事件管理系统-项目完成情况汇总.docx   # 阶段性记录
└─ README.md
```

## 架构与数据流

### 系统架构

```mermaid
flowchart LR
    subgraph Client[浏览器端]
        FE["前台 Vue 3<br/>首页 / 新闻 / 事件 / 个人中心"]
        BE["后台 Vue 3<br/>编辑 / 审核 / 管理员 / 研判"]
    end

    subgraph Proxy[接入层]
        NG["Nginx 或 Vite 代理<br/>/api 转发到后端"]
    end

    subgraph Server[Spring Boot 3 后端]
        JWT["JwtInterceptor<br/>JWT 解析与角色校验"]
        CTRL["Controller<br/>统一 Result 响应"]
        SVC["Service<br/>业务规则与权限二次校验"]
        MAP["MyBatis-Plus Mapper"]
    end

    DB[("MySQL 8<br/>news_event")]

    FE --> NG
    BE --> NG
    NG --> JWT --> CTRL --> SVC --> MAP --> DB
    CTRL -->|"JSON 响应"| FE
    CTRL -->|"JSON 响应"| BE
```

### 新闻与事件流转

```mermaid
flowchart TD
    A["EDITOR 创建或编辑新闻/事件"] --> B["提交新闻审核"]
    B --> C{"REVIEWER 审核"}
    C -->|通过| D["发布新闻"]
    C -->|驳回| A
    D --> E["前台新闻详情 / 事件详情 / 首页"]
    D --> F["ANALYST 研判统计与 CSV 简报"]
    E --> G["用户收藏事件 / 个人中心查看最新动态"]
    H["ADMIN 用户、信源、标签、日志管理"] --> E
```

## 本地启动

### 1. 初始化数据库

使用 DBeaver 或 MySQL 客户端依次执行：

```text
sql/schema.sql
sql/seed.sql
```

命令行方式（cmd）：

```bat
mysql -uroot -p --default-character-set=utf8mb4 < sql\schema.sql
mysql -uroot -p --default-character-set=utf8mb4 < sql\seed.sql
```

默认数据库名：`news_event`。

`seed.sql` 是可重复执行的：固定主键 + `ON DUPLICATE KEY UPDATE`。重复执行不会删除行，也不会新增重复行；对于仍为旧占位链接的新闻 1-12，会条件更新 `source_url`，对于为空的背景、最新进展、要点摘录等字段会用 `COALESCE` 补齐。已存在的非空内容不会被覆盖。

### 2. 已有数据库升级内容字段

如果数据库是在新增内容字段之前创建的，需要先执行升级脚本，再执行扩充后的种子数据：

```bat
mysql -uroot -p --default-character-set=utf8mb4 < sql\upgrade-content-fields.sql
mysql -uroot -p --default-character-set=utf8mb4 < sql\seed.sql
```

升级脚本完成：

- `event.description`：事件背景，`TEXT`
- `event.latest_progress`：最新进展，`VARCHAR(500)`
- `news.key_points`：要点摘录，`VARCHAR(1000)`

说明：

- 全新执行 `sql/schema.sql` 的数据库已经包含上述字段，不需要再执行升级脚本。
- MySQL 不支持 `ADD COLUMN IF NOT EXISTS`，升级脚本只应在尚未包含这些字段的数据库执行一次；如果字段已存在，请跳过该脚本。
- 升级脚本会只在字段为空时补齐已有事件 1-3 和新闻 1-12 的演示内容，不覆盖已编辑内容。

### 3. 启动后端

```powershell
cd backend
.\mvnw clean package -DskipTests
java -jar target\news-event-backend-1.0.0.jar
```

或在 IDEA 中运行 `NewsEventBackendApplication`。

- 地址：`http://localhost:8081`
- Hello 接口：`http://localhost:8081/api/hello`

`application.yml` 支持环境变量覆盖，冒号后的默认值仅用于本地开发：

| 环境变量 | 说明 | 本地默认值 |
|---|---|---|
| `DB_URL` | JDBC 地址 | `jdbc:mysql://localhost:3306/news_event?...` |
| `DB_USERNAME` | 数据库用户名 | `root` |
| `DB_PASSWORD` | 数据库密码 | `123456` |
| `JWT_SECRET` | JWT 密钥 | 本地占位密钥 |
| `JWT_EXPIRE_HOURS` | 令牌有效期（小时） | `24` |

### 4. 启动前端

```powershell
cd frontend
npm install
npm run dev
```

- 地址：`http://localhost:5173`
- Vite 将 `/api` 代理到 `http://localhost:8081`
- 生产构建：`npm run build`

### 5. Docker 启动（可选）

先构建后端 JAR 与前端 `dist`，再配置 `deploy/.env` 并启动：

```powershell
cd backend
.\mvnw clean package -DskipTests
cd ..\frontend
npm install
npm run build
cd ..
Copy-Item deploy\.env.example deploy\.env
# 修改 deploy\.env 中的数据库密码与 JWT 密钥
docker compose -f deploy/docker-compose.yml up -d --build
```

默认访问 `http://localhost:8080`。完整说明见 [deploy/README.md](deploy/README.md)。

已有 Docker 数据卷如果是在内容字段加入之前创建的，也需要在容器数据库中执行 `sql/upgrade-content-fields.sql` 后再执行 `sql/seed.sql`；全新数据卷直接使用当前 `sql/schema.sql` 即可。

## 测试账号

| 账号 | 角色 | 默认密码 | 主要用途 |
|---|---|---|---|
| `admin` | 系统管理员 | `123456` | 用户、信源、标签、操作日志 |
| `editor` | 新闻编辑 | `123456` | 新闻、事件管理，提交审核 |
| `reviewer` | 审核编辑 | `123456` | 审核中心：通过、驳回、下线 |
| `analyst` | 研判分析员 | `123456` | 研判统计、图表和 CSV 导出 |
| `user` | 普通用户 | `123456` | 前台浏览、收藏事件、个人中心 |

密码使用 MD5 摘要存储，仅用于课程演示，正式上线前应升级为加盐哈希或 BCrypt。

## 角色权限

- `USER`：无后台菜单，只能使用前台浏览、收藏和个人中心。
- `EDITOR`：只能进入新闻管理、事件管理；不能访问审核、用户、信源、标签、日志页面。
- `REVIEWER`：只能进入审核台；不能修改新闻正文。
- `ADMIN`：只能管理用户、信源、标签、操作日志；不能进入新闻编辑页或审核台，不能直接发稿。
- `ANALYST`：只能查看研判统计，不能编辑或发布。

后端拦截器同时做角色校验，前端菜单和路由守卫不是唯一权限控制。

## 新增接口与参数

| 接口 | 权限 | 说明 |
|---|---|---|
| `GET /api/home/overview` | 公开 | 首页概览、高度关注事件、热门标签 |
| `GET /api/profile` | 登录 | 用户信息、收藏事件及最新动态 |
| `GET /api/news` | 公开/登录 | 新增 `tagId`、`sourceId`、`startDate`、`endDate`、`sort` 参数 |
| `GET /api/events` | 公开 | 新增 `eventType`、`focusLevel` 参数 |
| `GET /api/events/{id}` | 公开 | 返回内容字段、统计、信源分布、相关事件 |
| `GET /api/analytics` | 仅 ANALYST | 新增信源可信度、事件关注级别、审核通过率、标签热度 Top 10 |

## 接口测试

测试集合位于 [tests/news-event-system.postman_collection.json](tests/news-event-system.postman_collection.json)。当前集合包含：

- 原有主流程 12 条用例；
- 新增 15 个验收请求，覆盖首页概览、新闻标签/信源/日期/排序筛选、事件关注级别/类型筛选、事件详情统计、个人中心、未登录 401、编辑和管理员访问研判统计 403、组合筛选；
- 测试数据准备和 404 补充检查。

当前 Newman 结果为 **37 个请求、37 个断言全部通过**（原 12 条主流程用例仍全部保留并通过）。

```powershell
npx --yes newman run tests/news-event-system.postman_collection.json
```

运行前请确认后端已启动、数据库已初始化。测试会创建两条标题以 `AUTO_TEST_NEWS_` 开头、`source_url` 以 `https://auto-test.local/` 开头的测试新闻，测试后可按 [tests/README.md](tests/README.md) 的说明清理。

## 操作日志与研判统计

- 操作日志表：`operation_log`，记录登录、提交审核、审核通过、发布、驳回、下线等关键动作，字段包括操作人、动作、对象和时间。
- 管理员日志接口：`GET /api/logs`（仅 ADMIN）。
- 研判统计接口：`GET /api/analytics`（仅 ANALYST），返回：
  - 新闻总数、事件总数、待审数量；
  - 按地区统计、按事件类型统计、最近 7 天发布趋势；
  - 信源可信度分布、事件关注级别分布；
  - 审核通过率、审核通过数、审核驳回数；
  - 标签热度 Top 10。
- 研判统计页面使用 ECharts 渲染图表，并支持在浏览器端生成 CSV 研判简报。导出内容包含汇总指标和上述所有分布数据。

## 页面截图

以下截图来自当前种子数据的 Docker 演示环境，页面样式和字段以当前代码为准。

### 首页

展示平台数据概览、高度关注事件、最新新闻、追踪中事件和热门标签入口。

![首页](docs/screenshots/home.png)

### 事件详情

展示事件背景、最新进展、关联已发布新闻数、信源数、持续天数、最近更新时间、信源分布、相关事件推荐和时间线。

![事件详情](docs/screenshots/event-detail.png)

### 新闻详情

展示新闻摘要、要点摘录、标签、关联事件和原文入口。

![新闻详情](docs/screenshots/news-detail.png)

### 个人中心

登录后展示账号信息、收藏事件和每个收藏事件的最新已发布新闻。

![个人中心](docs/screenshots/profile.png)

### 研判统计

展示关键指标卡、6 个 ECharts 图表和 CSV 导出入口。

![研判统计](docs/screenshots/analytics.png)

## 前端依赖版本说明

当前 `frontend/package.json` 使用：

- Node 22.18+ / 24.12+
- Vite 8.x
- Vue Router 5.x
- Pinia 4.x
- ECharts 5.6.x

手册基线为 Node 18.18.2、Vite（随 Vue 3）、Vue Router 4.x、Pinia 2.x。若验收环境必须使用 Node 18，需要评估并降级 Vite、Vue Router、Pinia 等依赖，当前项目未做降级，以免破坏已验证通过的构建和页面。

# 国际新闻事件管理系统（v1.2）

基于 Spring Boot 3 + MyBatis-Plus + MySQL + Vue 3 + Element Plus + ECharts 的国际新闻事件管理系统，用于课程项目演示。系统以**中国主题为主、国际主题为辅**，覆盖新闻采编、审核发布、事件追踪、分类管理、批量导入、研判统计和角色工作台。

> 说明：仓库中的 `国际新闻事件管理系统-项目完成情况汇总.docx` 是阶段性汇总记录，不是当前完整功能说明。当前功能、数据规模、升级方式和测试结果以本 README、SQL 脚本和测试集为准。

## 项目定位

- 内容比例：中国主题约 80%，国际主题约 20%，允许 ±5% 浮动。
- 当前种子数据：事件 20 个中国主题 + 5 个国际主题（80% / 20%）；已发布新闻 80 条中国主题 + 22 条国际主题（78.43% / 21.57%）。
- 中国主题覆盖时政、外交、航天科技、经济高质量发展、科技创新、乡村振兴、民生保障、文化传承、生态文明、教育科技人才、区域协调发展、健康中国、数字经济、绿色低碳等方向。
- 国际主题保留红海航运、全球芯片供应链、欧洲能源转型、全球气候应对、加沙人道主义救援等对照内容，中东内容保留但不占主体。
- 信源以中国国内权威媒体为主：央视网、新华社、人民网、中国新闻网、中国政府网、光明网、经济日报、中国日报、中国青年报；国际信源保留路透社、BBC、半岛电视台少量对照。
- 原文链接以中国国内站点为主；演示数据使用“信源主页 + `#demo-news-<id>` 定位片段”的可访问地址，不代表具体文章原文，详情页保留原文入口但注明演示数据性质。
- 不引入 Spring Security、Redis、消息队列、自动爬虫；不批量复制外站全文、图片和视频；页面图片均为 AI 生成示意图，不热链外站图片。

## 技术栈

| 层次 | 技术 |
|---|---|
| 前端 | Vue 3、Vite 8、Element Plus、Pinia、Vue Router、Axios、ECharts 5 |
| 后端 | Spring Boot 3.3、MyBatis-Plus 3.5、JJWT 0.11、Bean Validation |
| 数据库 | MySQL 8.0 |
| 部署 | Docker Compose、Nginx |

## 功能概览

### 前台页面

- 首页：中国主题头条、大幅轮播图（4 张 hero 示意图，自动轮播、手动切换、指示器、悬停暂停）、要闻列表、高度关注事件、数据概览、分类新闻板块、事件追踪、热门标签、系统说明与课程项目声明页脚。
- 新闻列表：关键词、地区、分类、标签、信源、发布日期范围、排序（中国主题优先/最新/最早）；支持从导航分类和热门标签带参数进入。
- 事件列表：地区、状态、事件类型、关注级别筛选；默认中国主题优先。
- 新闻详情：分类、来源/发布时间/地区、封面图（含图注与“AI 生成示意图”署名）、摘要、要点摘录、详细介绍（正文配图插入段落之间）、所属事件、标签、原文链接、相关新闻推荐、图片加载失败兜底。
- 事件详情：事件封面、背景、最新进展、关键数据、信源分布、带小图的时间线、相关事件推荐。
- 个人中心：用户信息、收藏事件及最新动态、按收藏事件所属分类推荐新闻。
- 顶部导航：首页、时政、外交、国际、经济、科技、社会、文化、体育、生态、事件追踪；登录/个人中心入口。

### 角色工作台

登录后按角色进入专属工作台，菜单和落地页不同：

| 角色 | 落地页 | 菜单与功能 |
|---|---|---|
| EDITOR | `/admin/editor` | 采编工作台：稿件统计（草稿/待审/被驳回/已发布）、新建新闻、批量导入、待修改列表；另有新闻管理、事件管理。 |
| REVIEWER | `/admin/review` | 审核工作台：待审队列、稿件详情与原文核对、通过/驳回（驳回意见必填）/下线、我的审核记录、审核量统计。 |
| ADMIN | `/admin/dashboard` | 系统概览：用户、信源、标签、分类、新闻、事件数据概览，用户/信源/标签/分类管理，操作日志；不能进入新闻编辑和审核，不能直接发稿。 |
| ANALYST | `/admin/analytics` | 研判工作台：地区、分类、类型、趋势、可信度、关注级别、标签热度图表，高度关注事件，CSV 研判简报导出；只能查看和导出。 |
| USER | `/profile` | 个人中心：收藏事件与最新动态、按关注分类推荐新闻；无后台菜单。 |

### 新闻分类体系

分类与标签、地区、事件类型是不同维度。当前分类为：

- 时政、外交、国际、经济、科技、社会、文化、体育、生态。

分类支持公开列表查询、新闻按分类筛选、ADMIN 分类管理；新闻新增/编辑必须选择分类。管理员可在 `/admin/categories` 新增、编辑、删除分类；被新闻引用的分类不能删除。

### 详细介绍与图片

- `news.content`：详细介绍，种子新闻均为 3 段自写内容，页面在段落之间插入正文配图。
- `news.cover_image`、`news.content_image`、`news.image_caption`、`news.image_credit`。
- `event.cover_image`、`event.image_caption`、`event.image_credit`。
- 每条已发布新闻均有封面图和正文配图，每个事件均有封面图；图片加载失败自动切换 `fallback.svg`。
- 图注统一标注“示意图”，`image_credit` 为“AI 生成示意图”。
- 图片文件位于 `frontend/public/images/demo/`，引用格式为 `/images/demo/<文件名>`；来源与分配规则见 [docs/图片资源说明.md](docs/图片资源说明.md)。

### 批量导入（EDITOR）

- 下载 CSV 模板：`GET /api/editor/news/import/template`。
- 上传先预览校验：`POST /api/editor/news/import/preview`。
- 导入有效行：`POST /api/editor/news/import/commit`。
- 逐行检查必填项、分类/信源/事件/标签是否存在、图片路径是否来自图片包；`source_url` 同时检查数据库已有和文件内重复。
- 预览返回总行数、校验通过数、重复数、无效数和逐行报告；导入新闻默认为草稿，失败/重复行不会入库。
- 详细介绍用 `||` 分隔段落，要点摘录用 `|` 分隔，标签用 `|` 分隔。

### 研判统计

- ECharts 图表：地区分布、新闻分类统计、事件类型占比、最近 7 天发布趋势、信源可信度分布、事件关注级别分布、标签热度 Top 10。
- 指标卡：新闻总数、事件总数、待审数量、审核通过率/通过数/驳回数。
- 支持“导出研判简报（CSV）”，导出内容包含汇总指标和全部图表数据。
- 统计接口 `GET /api/analytics` 仅 ANALYST 可访问；CSV 在浏览器端生成。

## 演示数据规模

全新执行 `sql/schema.sql` + `sql/seed.sql` 后：

| 表 | 数量 |
|---|---:|
| `sys_role` | 5 |
| `sys_user` | 5 |
| `news_source` | 12 |
| `tag` | 36 |
| `news_category` | 9 |
| `event` | 25 |
| `news` | 130 |
| `news_tag` | 390 |
| `review_record` | 16 |
| `user_favorite_event` | 8 |
| `operation_log` | 17 |

关键比例与状态：

- 事件：中国主题 20 / 国际主题 5，中国主题占比 80.00%。
- 已发布新闻：中国主题 80 / 国际主题 22，中国主题占比 78.43%。
- 新闻状态：published 102、pending 8、draft 8、rejected 7、offline 5。
- 事件状态：tracking 25；关注级别 high 11、watch 11、normal 3。
- 最近 7 天已发布新闻：18 条。
- 每条新闻 3 个标签；每条已发布新闻均有 2 张图片；25 个事件均有封面图。
- 新闻发布时间使用相对当前时间的分钟偏移，130 条种子新闻时间全部不同，不再使用 2024 年固定时间。
- 已发布新闻的来源分布：中国国内信源 80 条、国际信源 22 条；信源可信度为 high 6、watch 5、normal 1。

新闻分类分布（种子数据）：

| 分类 | 新闻数 | 已发布 |
|---|---:|---:|
| 时政 | 8 | 6 |
| 外交 | 8 | 6 |
| 国际 | 32 | 22 |
| 经济 | 19 | 17 |
| 科技 | 18 | 16 |
| 社会 | 18 | 16 |
| 文化 | 8 | 6 |
| 体育 | 8 | 4 |
| 生态 | 11 | 9 |

说明：

- 本地库如果保留了手工新闻 13、额外测试用户或历史日志，属于本地验证数据，不等于种子数据规模；升级脚本和 seed 不删除这些数据。
- `seed.sql` 可重复执行，使用固定主键和全量 upsert 更新演示行；会重建种子演示新闻的标签关联，但不会删除手工新闻 13 等非种子数据。
- 旧占位链接 `https://example.com/news/<id>` 仅在仍为该占位值时才更新为当前信源主页定位链接。

## 图片资源

图片包已解压到 `frontend/public/images/demo/`，仓库根目录原 zip 已删除：

- 首页轮播 4 张：`hero-aerospace.webp`、`hero-high-speed-rail.webp`、`hero-green-ecology.webp`、`hero-tech-innovation.webp`
- 分类配图 8 张：`category-politics.webp`、`category-economy.webp`、`category-culture.webp`、`category-rural.webp`、`category-sports.webp`、`category-livelihood.webp`、`category-climate.webp`、`category-international-shipping.webp`
- 兜底占位图：`fallback.svg`

所有图片为 AI 生成示意图，用于课程演示，不代表真实新闻现场。图片分配规则和来源说明见 [docs/图片资源说明.md](docs/图片资源说明.md)。

## 架构与数据流

### 系统架构

```mermaid
flowchart LR
    subgraph Client[浏览器端]
        FE["前台 Vue 3<br/>首页 / 分类新闻 / 事件 / 个人中心"]
        BE["角色工作台 Vue 3<br/>采编 / 审核 / 系统管理 / 研判"]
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
    A["EDITOR 采编工作台创建/编辑或批量导入新闻"] --> B["提交审核"]
    B --> C{"REVIEWER 审核工作台"}
    C -->|通过| D["发布新闻"]
    C -->|驳回并填写意见| A
    D --> E["前台首页 / 分类新闻 / 新闻详情 / 事件详情"]
    D --> F["ANALYST 研判工作台与 CSV 简报"]
    E --> G["USER 收藏事件 / 个人中心推荐新闻"]
    H["ADMIN 系统管理工作台<br/>用户、信源、标签、分类、日志"] --> E
```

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
│  ├─ public/images/demo/           # AI 生成示意图与兜底图
│  ├─ src/api/                      # 接口封装
│  ├─ src/components/               # Layout / NewsImportDialog
│  ├─ src/router/                   # 路由与角色守卫
│  ├─ src/stores/                   # Pinia
│  ├─ src/utils/                    # 请求、演示图片、角色首页
│  └─ src/views/front|admin/        # 前台页面与角色工作台
├─ sql/
│  ├─ schema.sql                    # 建库建表（含分类、内容、图片字段）
│  ├─ seed.sql                      # 可重复执行种子数据
│  ├─ upgrade-category.sql          # 已有库升级：分类表与 category_id
│  ├─ upgrade-news-content.sql      # 已有库升级：详细介绍与图片字段
│  ├─ upgrade-china-positioning.sql # 已有库升级：内容再平衡与演示数据
│  └─ upgrade-content-fields.sql    # 历史脚本：v1.0 到 v1.1 内容字段
├─ tests/
│  ├─ news-event-system.postman_collection.json
│  ├─ fixtures/news-import.csv
│  ├─ cleanup-auto-test.sql
│  └─ README.md
├─ docs/
│  ├─ screenshots/                  # README 页面截图
│  └─ 图片资源说明.md
├─ deploy/                          # Docker / Nginx 部署配置
├─ 国际新闻事件管理系统-开发实施手册.docx
├─ 国际新闻事件管理系统-项目完成情况汇总.docx   # 阶段性记录
└─ README.md
```

## 本地启动

### 1. 初始化全新数据库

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

### 2. 已有数据库升级

v1.1 及更早数据库按以下顺序执行，不需要删库重建：

```bat
mysql -uroot -p --default-character-set=utf8mb4 < sql\upgrade-category.sql
mysql -uroot -p --default-character-set=utf8mb4 < sql\upgrade-news-content.sql
mysql -uroot -p --default-character-set=utf8mb4 < sql\upgrade-china-positioning.sql
mysql -uroot -p --default-character-set=utf8mb4 < sql\seed.sql
```

升级脚本说明：

| 脚本 | 作用 |
|---|---|
| `upgrade-category.sql` | 新建 `news_category`，增加 `news.category_id`，写入 9 个分类并回填已有新闻分类 |
| `upgrade-news-content.sql` | 增加 `news.content`、封面/正文图/图注/署名字段，增加事件封面/图注/署名字段，并回填演示图片 |
| `upgrade-china-positioning.sql` | 按中国 80% / 国际 20% 定位更新信源、标签、事件、新闻、日期、图片和内容，新增事件 21-25、新闻 109-131 |
| `seed.sql` | 导入或幂等更新种子数据；执行后数据规模与全新初始化一致 |

注意：

- MySQL 不支持 `ADD COLUMN IF NOT EXISTS`，两个结构升级脚本只应对缺少对应表/字段的数据库执行一次；字段已存在时跳过对应结构脚本。
- `seed.sql` 可重复执行，使用固定主键与全量 upsert 更新种子演示行，不删除手工新闻 13 等非种子数据。
- 如数据库早于 v1.1，先执行历史脚本 `upgrade-content-fields.sql`（v1.0 → v1.1 字段）再执行上述 v1.2 顺序。

### 3. 启动后端

```powershell
cd backend
.\mvnw clean package -DskipTests
java -jar target\news-event-backend-1.0.0.jar
```

或在 IDEA 中运行 `NewsEventBackendApplication`。

- 地址：`http://localhost:8081`
- Hello 接口：`http://localhost:8081/api/hello`

`application.yml` 支持环境变量覆盖：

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

默认访问 `http://localhost:8080`。端口冲突时可在 `deploy/.env` 修改 `FRONTEND_PORT`。更多部署说明见 [deploy/README.md](deploy/README.md)。

已有 Docker 数据卷升级顺序与本地一致：在 MySQL 容器中依次执行 `upgrade-category.sql`、`upgrade-news-content.sql`、`upgrade-china-positioning.sql`、`seed.sql`，不需要删除数据卷。操作示例见 [deploy/README.md](deploy/README.md)。

## 测试账号与角色权限

| 账号 | 角色 | 默认密码 | 主要用途 |
|---|---|---|---|
| `admin` | 系统管理员 | `123456` | 系统概览、用户、信源、标签、分类、操作日志 |
| `editor` | 新闻编辑 | `123456` | 采编工作台、新闻、事件、批量导入、提交审核 |
| `reviewer` | 审核编辑 | `123456` | 审核工作台、通过/驳回/下线、我的审核记录 |
| `analyst` | 研判分析员 | `123456` | 研判工作台、图表、高度关注事件、CSV 导出 |
| `user` | 普通用户 | `123456` | 前台、收藏事件、个人中心与推荐新闻 |

权限矩阵由 `JwtInterceptor` 统一控制：

- ADMIN 接口、用户/角色/操作日志接口仅 ADMIN；
- `/api/analytics` 仅 ANALYST；
- `/api/review/**` 仅 REVIEWER（EDITOR 只能读取自己稿件的审核记录）；
- `/api/editor/**` 仅 EDITOR；
- 新闻/事件写接口仅 EDITOR；
- 信源/标签/分类写接口仅 ADMIN；
- 个人中心接口要求登录，首页概览和前台只读接口公开。

前端菜单和路由守卫只是体验层，后端拦截器是最终权限边界。

## 新增/重要接口

| 接口 | 权限 | 说明 |
|---|---|---|
| `GET /api/home/overview` | 公开 | 首页头条、轮播、要闻、关注事件、分类板块、数据概览、标签 |
| `GET /api/categories` | 公开 | 分类列表 |
| `POST/PUT/DELETE /api/categories` | 仅 ADMIN | 分类管理 |
| `GET /api/news?categoryId=...` | 公开/登录 | 新闻分类筛选，另支持标签、信源、日期、排序等 |
| `GET /api/news/{id}` | 公开/登录 | 新闻内容、双图、正文、图片署名、相关新闻 |
| `GET /api/events/{id}` | 公开 | 事件封面、统计、信源分布、带图时间线、相关事件 |
| `GET/POST/PUT /api/news` | 读公开，写 EDITOR | 新闻新增/编辑必须选择分类 |
| `GET /api/editor/news/stats` | 仅 EDITOR | 采编稿件统计 |
| `GET /api/editor/news/import/template` | 仅 EDITOR | CSV 模板 |
| `POST /api/editor/news/import/preview` | 仅 EDITOR | 导入预览校验 |
| `POST /api/editor/news/import/commit` | 仅 EDITOR | 导入有效行（草稿） |
| `GET /api/review/stats` | 仅 REVIEWER | 审核量统计 |
| `GET /api/review/my-records` | 仅 REVIEWER | 我的审核记录 |
| `GET /api/profile` | 登录 | 用户信息、收藏事件与最新动态、按关注分类推荐新闻 |
| `GET /api/analytics` | 仅 ANALYST | 图表与统计、分类统计、高度关注事件数据源 |

## 接口测试

测试集合位于 [tests/news-event-system.postman_collection.json](tests/news-event-system.postman_collection.json)。当前集合包含：

- 原有主流程 12 条用例；
- 新增功能验收 15 个请求；
- 规范新增接口 20 个请求（分类、采编、CSV 导入、审核工作台、越权拒绝）；
- 测试数据准备、404 补充检查和 CSV 导入 fixture。

当前 Newman 结果为 **57 个请求、57 个测试脚本/断言全部通过**；已在本地 `8081` 和 Docker Nginx `18080` 各执行一次，均为 57/57。原有 12 条主流程用例仍保留并通过。

```powershell
npx --yes newman run tests/news-event-system.postman_collection.json
```

运行后清理：

```powershell
mysql -uroot -p123456 --default-character-set=utf8mb4 < tests/cleanup-auto-test.sql
```

测试会创建两条测试新闻、一条 CSV 导入草稿和一个临时分类；清理脚本会删除 `https://auto-test.local/` 前缀测试新闻、相关标签/审核记录/日志和未被引用的 `auto_test_cat_%` 分类。详细说明见 [tests/README.md](tests/README.md)。

## 页面截图

以下截图使用统一 Docker 种子数据环境生成。

### 首页轮播与门户首页

首页以中国主题头条开头，包含 4 张 hero 轮播图、要闻列表、高度关注事件、数据概览、9 个分类新闻板块、事件追踪、热门标签和课程项目声明页脚。

![首页轮播与门户首页](docs/screenshots/home.png)

### 五个角色工作台

| 角色 | 入口 | 截图 |
|---|---|---|
| EDITOR | `/admin/editor` | ![EDITOR 采编工作台](docs/screenshots/role-editor.png) |
| REVIEWER | `/admin/review` | ![REVIEWER 审核工作台](docs/screenshots/role-reviewer.png) |
| ADMIN | `/admin/dashboard` | ![ADMIN 系统管理工作台](docs/screenshots/role-admin.png) |
| ANALYST | `/admin/analytics` | ![ANALYST 研判工作台](docs/screenshots/role-analyst.png) |
| USER | `/profile` | ![USER 个人中心](docs/screenshots/role-user.png) |

### 详情与统计页面

- [新闻详情截图](docs/screenshots/news-detail.png)：封面图、图注、要点摘录、详细介绍、正文配图、原文链接和相关新闻。
- [事件详情截图](docs/screenshots/event-detail.png)：事件封面、事件背景、最新进展、关键数据、信源分布、带小图的时间线和相关事件。
- [个人中心截图](docs/screenshots/profile.png)：收藏事件、最新动态、按关注分类推荐新闻。
- [研判统计截图](docs/screenshots/analytics.png)：7 个 ECharts 图表、高度关注事件和 CSV 导出入口。

## 说明与限制

- 本项目的新闻标题、摘要、详细内容和图片均为课程演示内容；图片明确标注“AI 生成示意图”。
- 原文链接使用真实信源主页加演示定位片段，无法核实具体报道时不编造具体文章 URL；详情页原文入口仅供演示。
- 种子数据中的国际主题保留了红海、加沙等中东内容，但整体占比控制在约 20%。
- 本机演示库如果保留手工新闻 13、测试用户等额外数据，不会影响全新 `schema.sql` + `seed.sql` 的标准统计；升级和 seed 不删除这些数据。
- 当前前端依赖为 Node 22.18+ / 24.12+；手册的 Node 18.18.2 基线未强行降级，避免破坏已验证的 Vite/Vue Router/Pinia 构建。
- 没有自动向远程仓库 push；提交前请自行检查本地 diff 与数据备份。

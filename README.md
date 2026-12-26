# 国际新闻事件管理系统（v1.6.4 真实照片与图片灯箱版）

基于 Spring Boot 3 + MyBatis-Plus + MySQL + Vue 3 + Element Plus + ECharts 的国际新闻事件管理系统，用于课程项目演示。系统以**中国主题为主、国际主题为辅**，覆盖新闻采编、审核发布、事件追踪、分类主题页、个人关注与收藏、消息通知、批量导入、研判统计和五类角色个人中心。

> 说明：仓库中的 `国际新闻事件管理系统-项目完成情况汇总.docx` 是阶段性汇总记录，不是当前完整功能说明。当前功能、数据规模、升级方式和测试结果以本 README、SQL 脚本和测试集为准。
>
> **v1.6.4 当前版本**：245 个配图引用位均为真实照片，统一为 1280×720 WebP；当前共 235 张唯一在用图片，其中 230 张来自 Pexels，5 张为中国空间站、长征十号、“奋斗者”号和长江江豚的官方权威实拍并注明出处。8 条首页轮播直接复用对应新闻封面，其他同主题跨新闻复用也保持路径和内容一致。删除全部旧 AI 文件和未引用图片。前台所有图片引用统一带 `?v=20261226-topic-audit-1` 版本参数，Nginx 对 `/images/` 使用长期 immutable 缓存。新闻正文新增独立图注与署名，详情页封面图和正文图均可点击进入灯箱，支持放大、左右切换、关闭、键盘操作以及手机双指缩放与拖动。核对与验收见 `docs/v1.5.2全量图片核对清单.md`、`docs/真实照片对题复核清单.md`、`docs/真实照片不对题更换清单.md`。
> **v1.5.2 历史版本**：在 v1.5.1 基础上统一可点击标题为普通正文色与悬停下划线，返回上一页固定在页面右上角顶栏，长页面右下角增加回顶按钮；研判工作台高度关注事件可进入详情，图表卡片可查看明细。该版本曾使用本地 RealVisXL Lightning 重制 140 张专属图片，这些旧 AI 图片已在 v1.6.4 中全部替换。升级步骤见 [v1.4 部署升级步骤](#v14-部署升级步骤)，AI 配置与演示见 [AI 功能](#ai-功能)。
> **v1.4 补充完善**：账号安全概览与弹框改密、数据库驱动后台图标菜单、完整审核链与左右原文对照、事件多状态、完整公告、真实导入报告、通知详情、运营八标签页详情操作、可拖动 AI 悬浮按钮。补充验证脚本为 `sql/upgrade-v14-enhance.sql`。

## 项目定位

- 内容比例：中国主题约 80%，国际主题约 20%，允许 ±5% 浮动。
- 当前种子数据：事件 20 个中国主题 + 5 个国际主题（80% / 20%）；已发布新闻 66 条中国主题 + 16 条国际主题（80.49% / 19.51%）。
- 中国主题覆盖时政、外交、航天科技、经济高质量发展、科技创新、乡村振兴、民生保障、文化传承、生态文明、教育科技人才、区域协调发展、健康中国、数字经济、绿色低碳等方向。
- 国际主题保留红海航运、全球芯片供应链、欧洲能源转型、全球气候应对、加沙人道主义救援等对照内容，中东内容保留但不占主体。
- 信源以中国国内权威媒体为主：央视网、新华社、人民网、中国新闻网、中国政府网、光明网、经济日报、中国日报、中国青年报；国际信源保留路透社、BBC、半岛电视台少量对照。
- 原文链接以中国国内站点为主；演示数据使用“信源主页 + `#demo-news-<id>` 定位片段”的可访问地址，不代表具体文章原文，详情页保留原文入口但注明演示数据性质。
- 不引入 Spring Security、Redis、消息队列、自动爬虫；不批量复制外站全文和视频；页面图片均保存为本地 Pexels 实拍照片，不热链外站图片。

## 技术栈

| 层次 | 技术 |
|---|---|
| 前端 | Vue 3、Vite 8、Element Plus、Pinia、Vue Router、Axios、ECharts 5 |
| 后端 | Spring Boot 3.3、MyBatis-Plus 3.5、JJWT 0.11、Bean Validation |
| 数据库 | MySQL 8.0 |
| 部署 | Docker Compose、Nginx |

## 功能概览

### 前台页面

- 首页：中国主题头条、大幅轮播图（4 张已发布新闻配图，自动轮播、手动切换、指示器、悬停暂停）、要闻列表、高度关注事件、数据概览、9 个分类新闻板块（一行 4 张卡片）、“查看更多”进入分类主题页、事件追踪、热门标签、系统说明与课程项目声明页脚；整体约 3-4 屏。
- 分类主题页：共 10 个入口。每个分类有独立头部、该分类头条、轮播/大图区、要闻列表、分类相关高度关注事件、相关标签及分类全部新闻分页。“新闻资讯”是跨分类聚合频道，聚合全站已发布新闻；`/news` 保留为全站检索页（关键词、地区、标签、信源、日期、排序），与分类主题页分离。
- 新闻列表：全站新闻检索，支持关键词、地区、标签、信源、发布日期范围、排序（中国主题优先/最新/最早）；不再承担分类筛选，旧 `?categoryId=` 链接会跳转到对应分类主题页。
- 事件列表：地区、状态、事件类型、关注级别筛选；默认中国主题优先。
- 新闻详情：分类、来源/发布时间/地区、封面图（含图注与“演示配图”署名）、摘要、要点摘录、详细介绍（正文配图插入段落之间）、所属事件、标签、原文链接、相关新闻推荐、图片加载失败兜底。
- 事件详情：事件封面、背景、最新进展、关键数据、信源分布、带小图的时间线、相关事件推荐。
- USER 个人中心：默认头像与昵称/realName、部门方向、联系方式、个人简介可编辑保存；观看历史、我的关注、收藏事件、推荐新闻、账号安全。
- 五类角色个人中心（v1.3.1）：左侧菜单顺序固定、每板块使用后端真实数据。REVIEWER（个人信息、我的待办、我的审核记录、审核统计、消息通知、账号安全、我的收藏事件）；ADMIN（个人信息、账号安全、我的操作记录、消息通知、管理概览）；EDITOR（个人信息、我的稿件、我的导入记录、消息通知、个人采编统计、账号安全、我的收藏事件）；ANALYST（个人信息、我的关注、消息通知、个人研判统计、账号安全、我的收藏事件）；USER（观看历史、我的关注新闻、收藏事件、推荐新闻、账号安全）。
- 顶部导航：首页、新闻资讯、时政、外交、国际、经济、科技、社会、文化、体育、生态、事件追踪；登录/个人中心入口。

### 角色工作台

登录后按角色进入专属工作台，菜单和落地页不同：

| 角色 | 落地页 | 菜单与功能 |
|---|---|---|
| EDITOR | `/admin/editor` | 采编工作台：稿件统计（草稿/待审/被驳回/已发布）、新建新闻、批量导入、待修改列表；另有新闻管理、事件管理。 |
| REVIEWER | `/admin/review` | 审核工作台：待审队列、稿件详情与原文核对、通过/驳回（驳回意见必填）/下线、我的审核记录、审核量统计。 |
| ADMIN | `/admin/dashboard` | 系统概览：用户、信源、标签、分类、新闻、事件数据概览，用户/信源/标签/分类管理，操作日志；不能进入新闻编辑和审核，不能直接发稿。 |
| ANALYST | `/admin/analytics` | 研判工作台：地区、分类、类型、趋势、可信度、关注级别、标签热度图表，高度关注事件，CSV 研判简报导出；只能查看和导出。 |
| USER | `/profile` | 个人中心：资料与默认头像（realName 可编辑）、观看历史、我的关注、收藏事件、推荐新闻、账号安全；无后台菜单。 |

个人中心 `/profile` 按角色展示不同左侧菜单和右侧内容，均使用登录用户真实数据：

| 角色 | 左侧菜单（按页面实际顺序） |
|---|---|
| REVIEWER | 个人信息、我的待办（待审+需复核）、我的审核记录、审核统计、消息通知、账号安全、我的收藏事件；不展示推荐栏目 |
| ADMIN | 个人信息、账号安全、我的操作记录、消息通知、管理概览；不展示推荐与收藏 |
| EDITOR | 个人信息、我的稿件、我的导入记录、消息通知、个人采编统计、账号安全、我的收藏事件；不展示推荐 |
| ANALYST | 个人信息、我的关注（特别关注红心优先、普通关注灰心、新动态提示）、消息通知、个人研判统计、账号安全、我的收藏事件；不展示推荐 |
| USER | 个人信息、观看历史、我的关注新闻、我的收藏事件、按关注分类推荐新闻、账号安全 |

### 新闻分类体系

分类与标签、地区、事件类型是不同维度。当前分类为：

- 新闻资讯（跨分类聚合频道）、时政、外交、国际、经济、科技、社会、文化、体育、生态。

分类支持公开列表查询、新闻按分类筛选、ADMIN 分类管理；新闻新增/编辑必须选择分类。内置分类“新闻资讯”承担全站聚合，首页分类板块不重复展示该频道；管理员可在 `/admin/categories` 新增、编辑、删除分类，被新闻引用的分类不能删除，内置“新闻资讯”不能被删除或改编码。

### 详细介绍与图片

- `news.content`：82 条已发布新闻均为 4-6 段、约 600-1000 个中文字符（不含空白），包含事件背景、最新进展、各方反应/数据、影响与后续观察；`key_points` 固定 3 条。页面在段落之间插入正文配图。
- `news.cover_image`、`news.content_image`、`news.image_caption`、`news.image_credit`。
- `event.cover_image`、`event.image_caption`、`event.image_credit`。
- 82 条已发布新闻各有 2 张专属配图，共 164 张，全部来自 `news-001.webp` 至 `news-164.webp`，每张只使用一次，封面与正文图不同；待审/草稿/驳回/下线新闻暂用旧分类图。
- 25 个事件继续使用旧 `hero-*.webp`、`category-*.webp` 作为独立事件封面，不与 164 张已发布新闻配图重复。
- 每条已发布新闻均有封面图和正文配图，每个事件均有封面图；图片加载失败自动切换 `fallback.svg`。
- 封面图注标注“示意图”，正文配图区也标注“正文配图（示意图）”；`image_credit` 为“演示配图”。
- 图片文件位于 `frontend/public/images/demo/`，引用格式为 `/images/demo/news-XXX.webp`；82 条新闻的 id、标题、封面/正文图画面描述和文件名见 [docs/新闻配图清单.md](docs/新闻配图清单.md) 与 [docs/新闻配图清单.csv](docs/新闻配图清单.csv)。
- v1.3.1 已按实际画面逐张打开核对 164 张图片，并调整图片到更贴合版块的新闻；完整结果见 [docs/配图核对清单.md](docs/配图核对清单.md)。对仍然缺少对应画面素材的条目已如实标注。
- 82 条已发布新闻发布时间按事实年份和事实发生后窗口对齐（2024-2026），不再使用统一 2026-12 时间；完整清单和抽查见 [docs/时间对齐清单.md](docs/时间对齐清单.md)。

### 批量导入（EDITOR）

- 下载 CSV 模板：`GET /api/editor/news/import/template`。
- 上传先预览校验：`POST /api/editor/news/import/preview`。
- 导入有效行：`POST /api/editor/news/import/commit`。
- 逐行检查必填项、分类/信源/事件/标签是否存在、图片路径是否来自图片包；`source_url` 同时检查数据库已有和文件内重复。
- 预览返回总行数、校验通过数、重复数、无效数和逐行报告；导入新闻默认为草稿，失败/重复行不会入库。
- 每次 commit 成功后写入 `news_import_record`，编辑个人中心“我的导入记录”可查看文件名、处理数量和逐行报告。
- 详细介绍用 `||` 分隔段落，要点摘录用 `|` 分隔，标签用 `|` 分隔。

### 研判统计

- ECharts 图表：地区分布、新闻分类统计、事件类型占比、最近 7 天发布趋势、信源可信度分布、事件关注级别分布、标签热度 Top 10。
- 指标卡：新闻总数、事件总数、待审数量、审核通过率/通过数/驳回数。
- 支持“导出研判简报（CSV）”，导出内容包含汇总指标和全部图表数据；每次导出写入 `analyst_export_record`，分析员个人中心统计“简报导出次数”。
- 统计接口 `GET /api/analytics` 仅 ANALYST 可访问；CSV 在浏览器端生成。

## 演示数据规模

全新执行 `sql/schema.sql` + `sql/seed.sql` 后：

| 表 | 数量 |
|---|---:|
| `sys_role` | 5 |
| `sys_user` | 5 |
| `news_source` | 12 |
| `tag` | 36 |
| `news_category` | 10 |
| `event` | 25 |
| `news` | 130 |
| `news_tag` | 390 |
| `review_record` | 28 |
| `user_favorite_event` | 19 |
| `operation_log` | 26 |
| `user_view_history` | 8 |
| `user_follow` | 11 |
| `user_notification` | 19 |
| `news_import_record` | 3 |
| `sys_login_record` | 16 |
| `analyst_export_record` | 3 |

关键比例与状态：

- 事件：中国主题 20 / 国际主题 5，中国主题占比 80.00%。
- 已发布新闻：中国主题 66 / 国际主题 16，中国主题占比 80.49%。
- 新闻状态：published 82、pending 7、draft 7、rejected 4、offline 30。
- 事件状态：tracking 25；关注级别 high 11、watch 11、normal 3。
- 最近 7 天已发布新闻：4 条（2026-12-18 至 2026-12-24）。
- 每条新闻 3 个标签；每条已发布新闻均有 2 张唯一配图；25 个事件均有封面图。
- 82 条已发布新闻的 publish_time 按事实年份对齐（最早 2024-01-15，最晚 2026-12-22），发布时间彼此错开；`news.submit_time`、`review_record.create_time` 同步前移，首页/分析页近 7 天仍有 4 条数据。
- 已发布新闻的来源分布：中国国内信源 66 条、国际信源 16 条；信源可信度为 high 46、watch 28、normal 8。

新闻分类分布（种子数据）：

| 分类 | 新闻数 | 已发布 |
|---|---:|---:|
| 新闻资讯 | 0（跨分类聚合） | 82（聚合展示） |
| 时政 | 11 | 4 |
| 外交 | 8 | 4 |
| 国际 | 33 | 16 |
| 经济 | 19 | 14 |
| 科技 | 18 | 10 |
| 社会 | 18 | 11 |
| 文化 | 8 | 8 |
| 体育 | 8 | 8 |
| 生态 | 11 | 7 |

说明：

- 本地库如果保留了手工新闻 13、额外测试用户或历史日志，属于本地验证数据，不等于种子数据规模；升级脚本和 seed 不删除这些数据。
- `seed.sql` 可重复执行，使用固定主键和 `REPLACE INTO` 更新演示行；会重建种子演示新闻的标签关联，但不会删除手工新闻 13 等非种子数据。
- 旧占位链接 `https://example.com/news/<id>` 在种子中已统一为当前信源主页定位链接。

## 图片资源

图片包已解压到 `frontend/public/images/demo/`，仓库根目录原 `news-images-164.zip` 已删除：

- 已发布新闻配图 164 张：`news-001.webp` 至 `news-164.webp`，每张只使用一次，封面与正文图不同。
- 旧轮播/分类图 12 张仍保留：`hero-aerospace.webp`、`hero-high-speed-rail.webp`、`hero-green-ecology.webp`、`hero-tech-innovation.webp`、`category-politics.webp`、`category-economy.webp`、`category-culture.webp`、`category-rural.webp`、`category-sports.webp`、`category-livelihood.webp`、`category-climate.webp`、`category-international-shipping.webp`。它们现已全部作为 25 个事件的封面图，仍被页面引用，因此没有删除。
- 兜底占位图：`fallback.svg`。
- 新闻图片分配表：[docs/新闻配图清单.md](docs/新闻配图清单.md) / [docs/新闻配图清单.csv](docs/新闻配图清单.csv)。
- v1.3.1 逐张核对与调整记录：[docs/配图核对清单.md](docs/配图核对清单.md) / [docs/配图核对清单.csv](docs/配图核对清单.csv)。

所有图片为 演示配图，用于课程演示，不代表真实新闻现场。图片分配规则和来源说明见 [docs/图片资源说明.md](docs/图片资源说明.md)。

## 架构与数据流

### 系统架构

```mermaid
flowchart LR
    subgraph Client[浏览器端]
        FE["前台 Vue 3<br/>首页 / 分类主题页 / 事件 / 个人中心"]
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
    E --> G["USER 收藏事件 / 关注 / 观看历史 / 个人中心推荐新闻"]
    D --> I["REVIEWER / EDITOR / ANALYST 消息通知"]
    D --> J["关注对象新动态与特别关注提示"]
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
│  ├─ public/images/demo/           # 演示配图与兜底图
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
│  ├─ upgrade-v13.sql               # 已有库升级：v1.3 新表与“新闻资讯”分类
│  └─ upgrade-content-fields.sql    # 历史脚本：v1.0 到 v1.1 内容字段
├─ tests/
│  ├─ news-event-system.postman_collection.json
│  ├─ fixtures/news-import.csv
│  ├─ cleanup-auto-test.sql
│  └─ README.md
├─ docs/
│  ├─ screenshots/                  # README 页面截图
│  ├─ 新闻配图清单.md/.csv           # 82 条已发布新闻配图清单
│  ├─ 图片包-164说明.md              # 原始图片包说明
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

v1.3（commit 326ac71）数据库升级到 v1.3.1 修复版，不需要删库重建。依次执行：

```bat
mysql -uroot -p --default-character-set=utf8mb4 < sql\upgrade-v13-1.sql
mysql -uroot -p --default-character-set=utf8mb4 < sql\upgrade-v13-1-data.sql
mysql -uroot -p --default-character-set=utf8mb4 < sql\seed.sql
```

v1.2 数据库先补齐 v1.3 结构，再执行 v1.3.1：

```bat
mysql -uroot -p --default-character-set=utf8mb4 < sql\upgrade-v13.sql
mysql -uroot -p --default-character-set=utf8mb4 < sql\upgrade-v13-1.sql
mysql -uroot -p --default-character-set=utf8mb4 < sql\upgrade-v13-1-data.sql
mysql -uroot -p --default-character-set=utf8mb4 < sql\seed.sql
```

v1.1 及更早数据库先按 v1.2 顺序补齐结构，再执行 v1.3 和 v1.3.1：

```bat
mysql -uroot -p --default-character-set=utf8mb4 < sql\upgrade-category.sql
mysql -uroot -p --default-character-set=utf8mb4 < sql\upgrade-news-content.sql
mysql -uroot -p --default-character-set=utf8mb4 < sql\upgrade-china-positioning.sql
mysql -uroot -p --default-character-set=utf8mb4 < sql\upgrade-v13.sql
mysql -uroot -p --default-character-set=utf8mb4 < sql\upgrade-v13-1.sql
mysql -uroot -p --default-character-set=utf8mb4 < sql\upgrade-v13-1-data.sql
mysql -uroot -p --default-character-set=utf8mb4 < sql\seed.sql
```

升级脚本说明：

| 脚本 | 作用 |
|---|---|
| `upgrade-category.sql` | 新建 `news_category`，增加 `news.category_id`，写入分类并回填已有新闻分类 |
| `upgrade-news-content.sql` | 增加 `news.content`、封面/正文图/图注/署名字段，增加事件封面/图注/署名字段，并回填演示图片 |
| `upgrade-china-positioning.sql` | 按中国 80% / 国际 20% 定位更新信源、标签、事件、新闻、日期、图片和内容，新增事件 21-25、新闻 109-131 |
| `upgrade-v13.sql` | 新建 6 张 v1.3 表：`user_view_history`、`user_follow`、`user_notification`、`news_import_record`、`sys_login_record`、`analyst_export_record`；写入内置分类“新闻资讯”并调整排序 |
| `upgrade-v13-1.sql` | 增加 `sys_user` 资料字段、`news.submit_time`、`operation_log` 结果/IP、`sys_login_record` 结果字段；可重复执行 |
| `upgrade-v13-1-data.sql` | 配图互换、82 条事实年份与发布时间对齐、角色个人中心资料/审核/通知/历史/收藏种子补齐；可重复执行 |
| `seed.sql` | 全新初始化和幂等更新演示数据；使用固定主键与 `REPLACE INTO`，不删除手工新闻 13 等非种子数据 |

注意：

- `upgrade-v13-1.sql` 使用 `information_schema` 判断列是否存在，可以重复执行；`upgrade-v13-1-data.sql` 和 `seed.sql` 使用固定主键更新演示行。 
- `seed.sql` 的 82 条已发布新闻发布时间按事实年份固定在 2024-2026；当前演示日锚点为 2026-12，首页“近7天”有 4 条数据。 
- 如数据库早于 v1.1，先执行历史脚本 `upgrade-content-fields.sql`（v1.0 → v1.1 字段）再执行上述顺序。 
- 本地/Docker 若已运行旧前端，必须按下一节步骤重新打包、重建镜像并清浏览器缓存，否则会继续看到旧版个人中心。

### 2.1 旧版本升级后页面仍是旧版个人中心的排查

按以下顺序操作可保证实际运行页面为 v1.3.1：

1. 拉取当前代码，确认 `git log -1` 包含本次 v1.3.1 修复（不是仅拉取旧提交）。
2. 后端重新打包：`cd backend; .\mvnw clean package -DskipTests`。
3. 前端重新构建：`cd frontend; npm install; npm run build`。必须重新生成 `frontend/dist`，不能只重启容器。
4. 执行数据库升级：`upgrade-v13-1.sql`、`upgrade-v13-1-data.sql`（或 `seed.sql`）；旧库没有新列时新接口会报错，页面回退。
5. 重建镜像：`docker compose -f deploy/docker-compose.yml up -d --build`；如 Docker 层缓存可疑，使用 `docker compose -f deploy/docker-compose.yml build --no-cache frontend backend` 后再 `up -d`。
6. 清理浏览器缓存或强制刷新（Ctrl+F5），并确认页面页脚出现 `v1.3.1`。
7. 用 `editor` 登录打开 `/profile`，应看到顺序为“个人信息、我的稿件、我的导入记录、消息通知、个人采编统计、账号安全、我的收藏事件”的 7 个菜单。管理员和审核编辑同理不会出现“按关注分类推荐新闻”。
8. Nginx 已对 `index.html` 设置 `Cache-Control: no-store`，对带 hash 的静态资源设置长缓存，避免旧入口继续加载旧 JS。

如果仍然看到旧页面，优先检查：是否把 `frontend/dist` 打进了镜像、是否重建了 `frontend` 容器、是否从 `18080`/`8080` 访问了另一个旧容器、是否浏览器缓存了旧 `index.html`。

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

默认端口示例为 `8080`；当前本机 `deploy/.env` 配置为 `FRONTEND_PORT=18080`，访问 `http://localhost:18080`。端口冲突时可在 `deploy/.env` 修改 `FRONTEND_PORT`。更多部署说明见 [deploy/README.md](deploy/README.md)。

已有 Docker 数据卷升级顺序与本地一致：v1.3 库执行 `upgrade-v13-1.sql`、`upgrade-v13-1-data.sql`、`seed.sql`；v1.2 库再加 `upgrade-v13.sql`；v1.1 及更早库再补 `upgrade-category.sql`、`upgrade-news-content.sql`、`upgrade-china-positioning.sql`。不需要删除数据卷。升级后必须 `docker compose -f deploy/docker-compose.yml up -d --build` 重建前端镜像并清浏览器缓存，详细命令见 [deploy/README.md](deploy/README.md)。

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
- `/api/profile/admin/overview` 仅 ADMIN；`/api/profile/analyst/stats` 仅 ANALYST；
- `/api/analytics`、`/api/analytics/export-record` 仅 ANALYST；
- `/api/review/**` 仅 REVIEWER（EDITOR 只能读取自己稿件的审核记录）；
- `/api/editor/**` 仅 EDITOR；
- 新闻/事件写接口仅 EDITOR；
- 信源/标签/分类写接口仅 ADMIN；
- 个人中心、观看历史、关注/特别关注、通知、账号安全要求登录，且只能访问/操作当前登录用户自己的数据；
- 分类主题页、首页概览和前台只读接口公开。

前端菜单和路由守卫只是体验层，后端拦截器是最终权限边界。

## 新增/重要接口

| 接口 | 权限 | 说明 |
|---|---|---|
| `GET /api/home/overview` | 公开 | 首页头条、轮播、要闻、关注事件、9 个分类板块、数据概览、标签 |
| `GET /api/categories` | 公开 | 10 个分类列表（含“新闻资讯”） |
| `GET /api/categories/{id}/theme` | 公开 | 分类主题页：头条、轮播、要闻、高度关注事件、标签、新闻分页；“新闻资讯”聚合全站 |
| `POST/PUT/DELETE /api/categories` | 仅 ADMIN | 分类管理；内置“新闻资讯”不能删除或改编码 |
| `GET /api/news?categoryId=...` | 公开/登录 | 新闻分类筛选，另支持标签、信源、日期、排序等 |
| `GET /api/news/{id}` | 公开/登录 | 新闻内容、双图、正文、图片署名、相关新闻；登录后写入观看历史 |
| `GET /api/events/{id}` | 公开 | 事件封面、统计、信源分布、带图时间线、相关事件；登录后写入观看历史 |
| `GET/POST/PUT /api/news` | 读公开，写 EDITOR | 新闻新增/编辑必须选择分类 |
| `GET /api/editor/news/stats` | 仅 EDITOR | 采编稿件统计、通过率、驳回数与 7 天趋势 |
| `GET /api/editor/news/works` | 仅 EDITOR | 我的稿件：草稿/待审/驳回/已发布分组 |
| `GET /api/editor/news/import/records` | 仅 EDITOR | 我的导入记录与逐行报告 |
| `GET /api/editor/news/import/template` | 仅 EDITOR | CSV 模板 |
| `POST /api/editor/news/import/preview` | 仅 EDITOR | 导入预览校验 |
| `POST /api/editor/news/import/commit` | 仅 EDITOR | 导入有效行（草稿）并写入导入记录 |
| `GET /api/review/stats` | 仅 REVIEWER | 审核量统计、复核数与 7 天趋势 |
| `GET /api/review/my-records` | 仅 REVIEWER | 我的审核记录 |
| `GET /api/review/recheck` | 仅 REVIEWER | 被退回后重新提交、需要复核的稿件 |
| `GET /api/profile` | 登录 | 资料、头像、创建时间、角色收藏；USER 额外返回按关注/收藏生成的推荐新闻 |
| `PUT /api/profile` | 登录 | 修改真实姓名 |
| `PUT /api/profile/password` | 登录 | 校验旧密码后修改密码 |
| `GET/DELETE /api/profile/history` | 登录 | 我的观看历史与清空 |
| `GET /api/profile/logins` | 登录 | 最近登录记录 |
| `GET /api/profile/admin/overview` | 仅 ADMIN | 管理概览 |
| `GET /api/profile/analyst/stats` | 仅 ANALYST | 个人关注/特别关注/导出次数与主题趋势 |
| `GET/POST /api/follows` | 登录 | 我的关注列表、新增关注（NEWS/EVENT/CATEGORY/TAG） |
| `GET /api/follows/check` | 登录 | 查询目标是否已关注及特别关注状态 |
| `PUT/DELETE /api/follows/{id}` | 登录 | 切换特别关注、取消关注；仅本人可操作 |
| `GET /api/notifications` | 登录 | 消息通知与未读数 |
| `PUT /api/notifications/{id}/read` | 登录 | 标记单条已读；仅本人 |
| `PUT /api/notifications/read-all` | 登录 | 全部已读；仅本人 |
| `GET /api/logs?mine=1` | 仅 ADMIN | 我的管理操作记录 |
| `POST /api/analytics/export-record` | 仅 ANALYST | 记录一次研判简报导出 |
| `GET /api/analytics` | 仅 ANALYST | 图表与统计、分类统计、高度关注事件数据源 |

## 接口测试

测试集合位于 [tests/news-event-system.postman_collection.json](tests/news-event-system.postman_collection.json)。当前集合包含：

- 原有主流程 12 条用例；
- 新增功能验收 15 个请求；
- 规范新增接口 20 个请求（分类、采编、CSV 导入、审核工作台、越权拒绝）；
- v1.3 分类主题页与角色个人中心 28 个请求（主题页、关注/特别关注、观看历史、通知、编辑/审核/管理员/分析员个人中心、权限拒绝）；
- 测试数据准备、404 补充检查和 CSV 导入 fixture。

当前 Newman 结果为 **85 个请求、85 个测试脚本/断言全部通过**；v1.3.1 已在 Docker Nginx `18080` 执行一次，结果为 85/85。原有 12 条主流程用例仍保留并通过。v1.3.1 新增的个人资料字段、审核记录筛选分页、管理操作筛选分页、通知新类型、编辑/审核/管理员/分析员统计字段，另行通过接口实测核对（见文末 v1.3.1 汇总）。

```powershell
npx --yes newman run tests/news-event-system.postman_collection.json
```

运行后清理：

```powershell
mysql -uroot -p123456 --default-character-set=utf8mb4 < tests/cleanup-auto-test.sql
```

测试会创建两条测试新闻、一条 CSV 导入草稿、一条测试通知和一个临时分类；清理脚本会删除 `https://auto-test.local/` 前缀测试新闻、相关标签/审核记录/日志/通知、自动化测试导入记录和未被引用的 `auto_test_cat_%` 分类。详细说明见 [tests/README.md](tests/README.md)。

## 页面截图

以下 v1.3.1 截图使用统一 Docker 种子/升级数据环境（`http://localhost:18080`）生成，位于 `docs/screenshots/v131/`；v1.3 旧截图保留在 `docs/screenshots/v13/` 作为历史参考。

### 首页（v1.3.1）

首页以中国主题头条开头，包含 4 张轮播、4 条要闻、4 个高度关注事件、数据概览、9 个分类板块、3 个事件追踪、热门标签和课程项目声明页脚。最终数据中“近7天更新”为 4 条。

![首页（v1.3.1）](docs/screenshots/v131/v131-home.png)

### 分类主题页（v1.3.1）

| 分类 | 入口 | 截图 |
|---|---|---|
| 新闻资讯（跨分类聚合） | `/category/10` | [v131-category-news.png](docs/screenshots/v131/v131-category-news.png) |
| 时政 | `/category/1` | [v131-category-politics.png](docs/screenshots/v131/v131-category-politics.png) |
| 外交 | `/category/2` | [v131-category-diplomacy.png](docs/screenshots/v131/v131-category-diplomacy.png) |
| 国际 | `/category/3` | [v131-category-international.png](docs/screenshots/v131/v131-category-international.png) |
| 经济 | `/category/4` | [v131-category-economy.png](docs/screenshots/v131/v131-category-economy.png) |
| 科技 | `/category/5` | [v131-category-technology.png](docs/screenshots/v131/v131-category-technology.png) |
| 社会 | `/category/6` | [v131-category-society.png](docs/screenshots/v131/v131-category-society.png) |
| 文化 | `/category/7` | [v131-category-culture.png](docs/screenshots/v131/v131-category-culture.png) |
| 体育 | `/category/8` | [v131-category-sports.png](docs/screenshots/v131/v131-category-sports.png) |
| 生态 | `/category/9` | [v131-category-ecology.png](docs/screenshots/v131/v131-category-ecology.png) |

### 五类角色个人中心（v1.3.1）

#### EDITOR（7 板块，顺序固定）

| 序号 | 板块 | 截图 |
|---:|---|---|
| 1 | 个人信息 | [v131-editor-01-个人信息.png](docs/screenshots/v131/v131-editor-01-个人信息.png) |
| 2 | 我的稿件 | [v131-editor-02-我的稿件.png](docs/screenshots/v131/v131-editor-02-我的稿件.png) |
| 3 | 我的导入记录 | [v131-editor-03-我的导入记录.png](docs/screenshots/v131/v131-editor-03-我的导入记录.png) |
| 4 | 消息通知 | [v131-editor-04-消息通知.png](docs/screenshots/v131/v131-editor-04-消息通知.png) |
| 5 | 个人采编统计 | [v131-editor-05-个人采编统计.png](docs/screenshots/v131/v131-editor-05-个人采编统计.png) |
| 6 | 账号安全 | [v131-editor-06-账号安全.png](docs/screenshots/v131/v131-editor-06-账号安全.png) |
| 7 | 我的收藏事件 | [v131-editor-07-我的收藏事件.png](docs/screenshots/v131/v131-editor-07-我的收藏事件.png) |

#### ADMIN（5 板块，顺序固定）

| 序号 | 板块 | 截图 |
|---:|---|---|
| 1 | 个人信息 | [v131-admin-01-个人信息.png](docs/screenshots/v131/v131-admin-01-个人信息.png) |
| 2 | 账号安全 | [v131-admin-02-账号安全.png](docs/screenshots/v131/v131-admin-02-账号安全.png) |
| 3 | 我的操作记录 | [v131-admin-03-我的操作记录.png](docs/screenshots/v131/v131-admin-03-我的操作记录.png) |
| 4 | 消息通知 | [v131-admin-04-消息通知.png](docs/screenshots/v131/v131-admin-04-消息通知.png) |
| 5 | 管理概览 | [v131-admin-05-管理概览.png](docs/screenshots/v131/v131-admin-05-管理概览.png) |

#### REVIEWER（7 板块，顺序固定）

| 序号 | 板块 | 截图 |
|---:|---|---|
| 1 | 个人信息 | [v131-reviewer-01-个人信息.png](docs/screenshots/v131/v131-reviewer-01-个人信息.png) |
| 2 | 我的待办 | [v131-reviewer-02-我的待办.png](docs/screenshots/v131/v131-reviewer-02-我的待办.png) |
| 3 | 我的审核记录 | [v131-reviewer-03-我的审核记录.png](docs/screenshots/v131/v131-reviewer-03-我的审核记录.png) |
| 4 | 审核统计 | [v131-reviewer-04-审核统计.png](docs/screenshots/v131/v131-reviewer-04-审核统计.png) |
| 5 | 消息通知 | [v131-reviewer-05-消息通知.png](docs/screenshots/v131/v131-reviewer-05-消息通知.png) |
| 6 | 账号安全 | [v131-reviewer-06-账号安全.png](docs/screenshots/v131/v131-reviewer-06-账号安全.png) |
| 7 | 我的收藏事件 | [v131-reviewer-07-我的收藏事件.png](docs/screenshots/v131/v131-reviewer-07-我的收藏事件.png) |

#### ANALYST（6 板块，顺序固定）

| 序号 | 板块 | 截图 |
|---:|---|---|
| 1 | 个人信息 | [v131-analyst-01-个人信息.png](docs/screenshots/v131/v131-analyst-01-个人信息.png) |
| 2 | 我的关注 | [v131-analyst-02-我的关注.png](docs/screenshots/v131/v131-analyst-02-我的关注.png) |
| 3 | 消息通知 | [v131-analyst-03-消息通知.png](docs/screenshots/v131/v131-analyst-03-消息通知.png) |
| 4 | 个人研判统计 | [v131-analyst-04-个人研判统计.png](docs/screenshots/v131/v131-analyst-04-个人研判统计.png) |
| 5 | 账号安全 | [v131-analyst-05-账号安全.png](docs/screenshots/v131/v131-analyst-05-账号安全.png) |
| 6 | 我的收藏事件 | [v131-analyst-06-我的收藏事件.png](docs/screenshots/v131/v131-analyst-06-我的收藏事件.png) |

#### USER

USER 个人中心未在本次 4 个角色重点验收中重拍，仍保留 [v13-profile-user.png](docs/screenshots/v13/v13-profile-user.png) 作为历史参考。

### 消息通知与新闻详情

- [EDITOR 消息通知（v1.3.1）](docs/screenshots/v131/v131-editor-04-消息通知.png)：系统通知、审核通过/驳回、稿件评论、稿件被专题引用，未读/已读/查看入口。
- [REVIEWER 消息通知（v1.3.1）](docs/screenshots/v131/v131-reviewer-05-消息通知.png)：待审、重新提交提醒、标记已读。
补图后的 11 张新闻详情（含新正文图/封面与图注）：

| 新闻ID | 详情截图 |
|---:|---|
| 5 | [v131-news-detail-005.png](docs/screenshots/v131/v131-news-detail-005.png) |
| 15 | [v131-news-detail-015.png](docs/screenshots/v131/v131-news-detail-015.png) |
| 17 | [v131-news-detail-017.png](docs/screenshots/v131/v131-news-detail-017.png) |
| 36 | [v131-news-detail-036.png](docs/screenshots/v131/v131-news-detail-036.png) |
| 48 | [v131-news-detail-048.png](docs/screenshots/v131/v131-news-detail-048.png) |
| 49 | [v131-news-detail-049.png](docs/screenshots/v131/v131-news-detail-049.png) |
| 56 | [v131-news-detail-056.png](docs/screenshots/v131/v131-news-detail-056.png) |
| 57 | [v131-news-detail-057.png](docs/screenshots/v131/v131-news-detail-057.png) |
| 65 | [v131-news-detail-065.png](docs/screenshots/v131/v131-news-detail-065.png) |
| 111 | [v131-news-detail-111.png](docs/screenshots/v131/v131-news-detail-111.png) |
| 129 | [v131-news-detail-129.png](docs/screenshots/v131/v131-news-detail-129.png) |

- 历史 v1.3 新闻详情截图保留在 [v13-news-detail.png](docs/screenshots/v13/v13-news-detail.png)，仅作历史参考。

### 角色工作台（既有截图）

| 角色 | 入口 | 截图 |
|---|---|---|
| EDITOR | `/admin/editor` | ![EDITOR 采编工作台](docs/screenshots/role-editor.png) |
| REVIEWER | `/admin/review` | ![REVIEWER 审核工作台](docs/screenshots/role-reviewer.png) |
| ADMIN | `/admin/dashboard` | ![ADMIN 系统管理工作台](docs/screenshots/role-admin.png) |
| ANALYST | `/admin/analytics` | ![ANALYST 研判工作台](docs/screenshots/role-analyst.png) |
| USER | `/profile` | [v13-profile-user.png](docs/screenshots/v13/v13-profile-user.png) |

### 详情与统计页面

- [新闻详情截图（v1.3）](docs/screenshots/v13/v13-news-detail.png)：封面图、图注、要点摘录、详细介绍、正文配图、关注按钮、原文链接和相关新闻。
- [事件详情截图](docs/screenshots/event-detail.png)：事件封面、事件背景、最新进展、关键数据、信源分布、带小图的时间线和相关事件。
- [研判统计截图](docs/screenshots/analytics.png)：ECharts 图表、高度关注事件和 CSV 导出入口。

## v1.3.1 修复汇总

本次在 `326ac71`（v1.3）基础上增量修复，保留原有权限矩阵、审核流程和中国 80 / 国际 20 结构：

- 配图：逐张打开核对 164 张图片；2026-12-24 补齐 11 张新图，并在 164 张内部完成 29 条整体重排；当前 53 条直接相符、29 条已调整、0 条基本相符/素材限制。清单见 [docs/配图核对清单.md](docs/配图核对清单.md)。
- 时间：82 条已发布新闻全部按事实年份回填 `publish_time`，并同步 `submit_time`、`review_record.create_time`；最早 2024-01-15，最晚 2026-12-22，近 7 天仍有 4 条。清单见 [docs/时间对齐清单.md](docs/时间对齐清单.md)。
- EDITOR 个人中心：7 板块，顺序为个人信息、我的稿件、我的导入记录、消息通知、个人采编统计、账号安全、我的收藏事件。
- ADMIN 个人中心：5 板块，顺序为个人信息、账号安全、我的操作记录、消息通知、管理概览。
- REVIEWER 个人中心：7 板块，顺序为个人信息、我的待办、我的审核记录、审核统计、消息通知、账号安全、我的收藏事件。
- ANALYST 个人中心：6 板块，顺序为个人信息、我的关注、消息通知、个人研判统计、账号安全、我的收藏事件。
- 收藏事件：编辑、审核、分析员和用户收藏区均提供“取消收藏”按钮；分析员可将收藏事件一键设为特别关注，实际写入关注表。
- 数据与接口：`schema.sql`、`seed.sql`、`upgrade-v13-1.sql`、`upgrade-v13-1-data.sql` 已同步；新增 `submit_time`、用户画像字段、操作结果/IP、登录结果、通知新类型、审核记录筛选分页、管理操作日期筛选、角色统计分布和 7/30 天趋势。
- 验证：`mvnw -DskipTests package`、`npm run build`、Docker 前端镜像重建、Docker 18080 API 实测、Newman 85/85、47 张 v1.3.1 截图（首页、10 个分类页、4 个角色 25 个板块、11 张补图新闻详情）均已完成。
- 未解决限制：无。5、15、17、36、48、49、56、57、65、129、111 的素材缺口已由补图补齐；164 张均完成分配与核对。

## v1.4 综合改造

### 五部分完成情况

1. **导航与页面丰富化**：顶部导航改为全宽布局，站名靠左、12 个栏目完整显示、用户操作靠右；1366/1920 两种宽度均无截断。首页改为央视式左侧大图 + 右侧 8 条头条列表，自动轮播、悬停切换、当前项红色高亮；内容区放宽到 1880px，新增热度排行、最新评论、系统公告、友情链接、数据条和分类主题色。分类页、新闻详情、事件详情、个人中心、研判分析页同步全宽丰富化。
2. **数据库扩充到 40 张表**：保留原 17 张表，新增 23 张表，数据库表与后端实体类均为 40 个。每张新表均提供 Entity、Mapper、Service、Controller、seed 演示数据、权限校验与前端入口。
3. **图片重复与新闻状态治理**：已确认运行数据库为 Docker 容器 `news-event-mysql` 内的 `news_event`，执行 v1.3、v1.3.1、v1.4 升级脚本与最新 `seed.sql`。当前状态为 `published 82 / offline 30 / pending 7 / draft 7 / rejected 4`；前台新闻列表强制 `frontOnly` 查询仅返回已发布新闻，并排除旧 `category-*` 分类图；82 条已发布新闻对应 82 张唯一封面。
4. **news-037 配图替换**：`frontend/public/images/demo/news-037.webp` 已替换为包含中心支轴喷灌机、喷灌水雾与滴灌管带的同名示意图；数据库图注与配图清单同步为“喷灌机与滴灌农田（示意图）”。
5. **5 项 AI 功能**：完成统一 `AiService`、DeepSeek/通义千问 OpenAI 兼容接口配置、无 Key/失败本地降级、`ai_task_record` 留痕、AI 模型/本地模拟标识、人工核实声明、loading/重试及管理员 AI 调用统计。

### 40 张表数据库设计

| # | 表名 | 用途 | 主要字段 | 主要关系 |
|---:|---|---|---|---|
| 1 | `sys_role` | 五类角色定义 | `id`、`role_code`、`role_name` | 被 `sys_user`、`sys_role_menu`、`sys_role_permission` 引用 |
| 2 | `sys_user` | 用户账号与个人资料、账号安全 | `username`、`password`、`real_name`、`password_update_time`、`password_strength`、`role_id`、`status` | 关联角色、新闻、评论、互动、积分、AI 会话等 |
| 3 | `news_source` | 新闻信源 | `source_name`、`source_type`、`trust_level` | 被 `news.source_id` 引用 |
| 4 | `news_category` | 10 个新闻分类 | `category_code`、`category_name`、`sort_order` | 被 `news.category_id` 引用 |
| 5 | `event` | 新闻事件与追踪状态 | `event_name`、`region`、`focus_level`、`cover_image` | 关联新闻、时间线、关联主体、用户收藏 |
| 6 | `news` | 新闻主表 | `title`、`summary`、`content`、`status`、`view_count` | 关联分类、信源、事件、评论、附件、版本 |
| 7 | `tag` | 新闻标签 | `tag_name`、`tag_type`、`status` | 通过 `news_tag` 与新闻多对多 |
| 8 | `review_record` | 审核通过/驳回/下线记录 | `news_id`、`reviewer_id`、`action`、`comment` | 关联新闻与审核人 |
| 9 | `news_tag` | 新闻-标签关联 | `news_id`、`tag_id` | 连接 `news` 与 `tag` |
| 10 | `user_favorite_event` | 用户收藏事件 | `user_id`、`event_id` | 连接用户与事件，联合唯一防重复 |
| 11 | `operation_log` | 角色操作审计 | `operator_id`、`action`、`target_type`、`detail` | 与备份记录联动 |
| 12 | `user_view_history` | 用户浏览历史 | `user_id`、`target_type`、`target_id`、`view_time` | 关联用户与新闻/事件 |
| 13 | `user_follow` | 新闻/事件/分类/标签关注 | `user_id`、`target_type`、`target_id`、`is_special` | 关联用户及关注目标 |
| 14 | `user_notification` | 业务通知 | `user_id`、`type`、`title`、`is_read` | 通知稿件、审核、反馈、举报、评论回复 |
| 15 | `news_import_record` | 批量导入记录与报告 | `editor_id`、`file_name`、`imported_rows`、`report_json` | 关联导入编辑 |
| 16 | `sys_login_record` | 登录成败记录 | `user_id`、`username`、`ip`、`result` | 关联用户 |
| 17 | `analyst_export_record` | 研判简报导出记录 | `user_id`、`file_name` | 关联分析员 |
| 18 | `news_comment` | 新闻评论与回复 | `news_id`、`user_id`、`parent_id`、`content`、`audit_status` | 关联新闻、用户和父评论 |
| 19 | `user_like` | 新闻/评论点赞 | `user_id`、`target_type`、`target_id` | 联合唯一防重复；目标为新闻或评论 |
| 20 | `event_timeline` | 事件纵向时间线 | `event_id`、`title`、`event_time`、`node_type`、`related_news_id` | 关联事件与可选新闻 |
| 21 | `sys_announcement` | 系统公告 | `title`、`content`、`announcement_type`、`status`、`publish_time` | 管理员发布，首页与个人中心读取 |
| 22 | `user_feedback` | 用户反馈与管理员回复 | `user_id`、`feedback_type`、`content`、`status`、`reply_content` | 关联提交用户与处理人 |
| 23 | `sys_dict` | 状态/类型枚举字典 | `dict_type`、`dict_label`、`dict_value`、`theme_color` | 前端下拉、标签读取 |
| 24 | `news_attachment` | 新闻附件 | `news_id`、`file_name`、`file_url`、`file_size` | 关联新闻与上传人；新闻删除级联清理 |
| 25 | `search_history` | 搜索历史与热门检索 | `user_id`、`keyword`、`result_count` | 关联登录用户 |
| 26 | `event_participant` | 事件关联国家/机构/人物 | `event_id`、`participant_type`、`participant_name`、`stance` | 关联事件 |
| 27 | `data_backup_record` | 数据备份记录 | `backup_name`、`backup_path`、`status`、`operator_id`、`operation_log_id` | 关联操作人和操作日志 |
| 28 | `sys_menu` | 数据库驱动后台菜单 | `parent_id`、`menu_code`、`menu_name`、`menu_path`、`menu_type` | 自关联父子菜单，被 `sys_role_menu` 引用 |
| 29 | `sys_role_menu` | 角色-菜单授权 | `role_id`、`menu_id` | 连接角色和菜单，联合唯一 |
| 30 | `sys_permission` | 细粒度操作权限定义 | `permission_code`、`permission_name`、`module`、`api_pattern` | 被 `sys_role_permission` 引用 |
| 31 | `sys_role_permission` | 角色-权限授权 | `role_id`、`permission_id` | 连接角色和权限，核心接口按此校验 |
| 32 | `news_version` | 新闻编辑版本历史 | `news_id`、`version_no`、`title`、`summary`、`content`、`change_note` | 关联新闻、分类、编辑人 |
| 33 | `sensitive_word` | 评论/稿件敏感词库 | `word`、`category`、`level`、`replacement`、`status` | 管理员维护，提交时自动校验 |
| 34 | `user_points` | 用户积分账户 | `user_id`、`total_points`、`level` | 与用户一对一 |
| 35 | `points_record` | 积分变动明细 | `user_id`、`change_points`、`reason_type`、`balance_after` | 关联用户；余额与总分一致 |
| 36 | `report_record` | 新闻/评论举报记录 | `reporter_id`、`target_type`、`target_id`、`status`、`handle_result` | 关联举报人、处理人 |
| 37 | `carousel_banner` | 首页央视式轮播配置 | `news_id`、`title`、`subtitle`、`image_url`、`sort_order`、`status` | 关联新闻；后台增删改排序上下线 |
| 38 | `ai_task_record` | AI 调用留痕统计 | `user_id`、`task_type`、`mode`、`success`、`duration_ms` | 关联调用用户；后台统计来源 |
| 39 | `ai_chat_session` | 登录用户 AI 会话 | `user_id`、`title`、`mode`、`message_count` | 关联用户，一对多消息 |
| 40 | `ai_chat_message` | AI 问答消息与引用 | `session_id`、`role`、`content`、`citations_json`、`chart_json`、`feedback` | 关联会话；引用新闻以 JSON 保存 |

### 全量 ER 图（40 张表）

```mermaid
erDiagram
  SYS_ROLE ||--o{ SYS_USER : assigns
  SYS_ROLE ||--o{ SYS_ROLE_MENU : grants
  SYS_ROLE ||--o{ SYS_ROLE_PERMISSION : grants
  SYS_MENU ||--o{ SYS_MENU : parent
  SYS_MENU ||--o{ SYS_ROLE_MENU : selected
  SYS_PERMISSION ||--o{ SYS_ROLE_PERMISSION : selected
  SYS_USER ||--o{ NEWS : creates
  SYS_USER ||--o{ NEWS_COMMENT : writes
  SYS_USER ||--o{ USER_LIKE : gives
  SYS_USER ||--o{ USER_FAVORITE_EVENT : favorites
  SYS_USER ||--o{ USER_VIEW_HISTORY : views
  SYS_USER ||--o{ USER_FOLLOW : follows
  SYS_USER ||--o{ USER_NOTIFICATION : receives
  SYS_USER ||--o{ NEWS_IMPORT_RECORD : imports
  SYS_USER ||--o{ SYS_LOGIN_RECORD : logs
  SYS_USER ||--o{ ANALYST_EXPORT_RECORD : exports
  SYS_USER ||--o{ USER_FEEDBACK : submits
  SYS_USER ||--o{ SEARCH_HISTORY : searches
  SYS_USER ||--o| USER_POINTS : owns
  SYS_USER ||--o{ POINTS_RECORD : earns
  SYS_USER ||--o{ REPORT_RECORD : reports
  SYS_USER ||--o{ AI_TASK_RECORD : invokes
  SYS_USER ||--o{ AI_CHAT_SESSION : chats
  SYS_USER ||--o{ AI_CHAT_MESSAGE : sends
  NEWS_SOURCE ||--o{ NEWS : supplies
  NEWS_CATEGORY ||--o{ NEWS : classifies
  NEWS_CATEGORY ||--o{ NEWS_VERSION : snapshots
  EVENT ||--o{ NEWS : contains
  EVENT ||--o{ EVENT_TIMELINE : has
  EVENT ||--o{ EVENT_PARTICIPANT : includes
  EVENT ||--o{ USER_FAVORITE_EVENT : favorited
  NEWS ||--o{ NEWS_TAG : tagged
  TAG ||--o{ NEWS_TAG : maps
  NEWS ||--o{ REVIEW_RECORD : reviewed
  NEWS ||--o{ NEWS_COMMENT : discussed
  NEWS ||--o{ NEWS_ATTACHMENT : attaches
  NEWS ||--o{ NEWS_VERSION : versions
  NEWS ||--o{ EVENT_TIMELINE : cited_by
  NEWS ||--o{ CAROUSEL_BANNER : featured
  NEWS_COMMENT ||--o{ NEWS_COMMENT : replies
  OPERATION_LOG ||--o{ DATA_BACKUP_RECORD : records
  AI_CHAT_SESSION ||--o{ AI_CHAT_MESSAGE : contains

  SYS_ROLE {
    bigint id PK
    string role_code
    string role_name
  }
  SYS_USER {
    bigint id PK
    string username
    long role_id
    int status
    datetime password_update_time
    string password_strength
  }
  NEWS_SOURCE {
    bigint id PK
    string source_name
    string trust_level
  }
  NEWS_CATEGORY {
    bigint id PK
    string category_code
    string category_name
  }
  EVENT {
    bigint id PK
    string event_name
    string region
    string status
  }
  NEWS {
    bigint id PK
    string title
    string status
    int view_count
  }
  TAG {
    bigint id PK
    string tag_name
    int status
  }
  REVIEW_RECORD {
    bigint id PK
    long news_id
    long reviewer_id
    string action
  }
  NEWS_TAG {
    bigint id PK
    long news_id
    long tag_id
  }
  USER_FAVORITE_EVENT {
    bigint id PK
    long user_id
    long event_id
  }
  OPERATION_LOG {
    bigint id PK
    long operator_id
    string action
    string result
  }
  USER_VIEW_HISTORY {
    bigint id PK
    long user_id
    string target_type
    long target_id
  }
  USER_FOLLOW {
    bigint id PK
    long user_id
    string target_type
    long target_id
  }
  USER_NOTIFICATION {
    bigint id PK
    long user_id
    string type
    int is_read
  }
  NEWS_IMPORT_RECORD {
    bigint id PK
    long editor_id
    string file_name
    int imported_rows
  }
  SYS_LOGIN_RECORD {
    bigint id PK
    long user_id
    string username
    string result
  }
  ANALYST_EXPORT_RECORD {
    bigint id PK
    long user_id
    string file_name
  }
  NEWS_COMMENT {
    bigint id PK
    long news_id
    long user_id
    long parent_id
    string audit_status
  }
  USER_LIKE {
    bigint id PK
    long user_id
    string target_type
    long target_id
  }
  EVENT_TIMELINE {
    bigint id PK
    long event_id
    string title
    datetime event_time
  }
  SYS_ANNOUNCEMENT {
    bigint id PK
    string title
    string announcement_type
    int status
  }
  USER_FEEDBACK {
    bigint id PK
    long user_id
    string title
    string status
  }
  SYS_DICT {
    bigint id PK
    string dict_type
    string dict_label
    string dict_value
  }
  NEWS_ATTACHMENT {
    bigint id PK
    long news_id
    string file_name
    string file_url
  }
  SEARCH_HISTORY {
    bigint id PK
    long user_id
    string keyword
    int result_count
  }
  EVENT_PARTICIPANT {
    bigint id PK
    long event_id
    string participant_type
    string participant_name
  }
  DATA_BACKUP_RECORD {
    bigint id PK
    string backup_name
    string status
    long operation_log_id
  }
  SYS_MENU {
    bigint id PK
    long parent_id
    string menu_code
    string menu_path
  }
  SYS_ROLE_MENU {
    bigint id PK
    long role_id
    long menu_id
  }
  SYS_PERMISSION {
    bigint id PK
    string permission_code
    string module
  }
  SYS_ROLE_PERMISSION {
    bigint id PK
    long role_id
    long permission_id
  }
  NEWS_VERSION {
    bigint id PK
    long news_id
    int version_no
    string title
  }
  SENSITIVE_WORD {
    bigint id PK
    string word
    string level
    int status
  }
  USER_POINTS {
    bigint id PK
    long user_id
    int total_points
    string level
  }
  POINTS_RECORD {
    bigint id PK
    long user_id
    int change_points
    int balance_after
  }
  REPORT_RECORD {
    bigint id PK
    long reporter_id
    string target_type
    string status
  }
  CAROUSEL_BANNER {
    bigint id PK
    long news_id
    string title
    int sort_order
    int status
  }
  AI_TASK_RECORD {
    bigint id PK
    long user_id
    string task_type
    string mode
    int success
  }
  AI_CHAT_SESSION {
    bigint id PK
    long user_id
    string title
    string mode
  }
  AI_CHAT_MESSAGE {
    bigint id PK
    long session_id
    string role
    text content
    int feedback
  }
```

### 新表板块入口与权限

| 新表 | 功能入口 | 角色与权限 |
|---|---|---|
| `news_comment` | 新闻详情评论区；后台运营管理 → 评论审核 | 登录用户 `comment:create`；审核/管理员 `comment:moderate` |
| `user_like` | 新闻详情点赞、评论点赞 | 登录角色 `like:toggle`，唯一键防重复 |
| `event_timeline` | 事件详情页纵向时间线 | 公共读取；编辑 `event:manage` 维护 |
| `sys_announcement` | 首页公告栏、个人中心系统公告；后台运营管理 | 公共读取；管理员 `announcement:manage` |
| `user_feedback` | 个人中心意见反馈；后台运营管理回复 | 登录用户提交；管理员 `feedback:handle` |
| `sys_dict` | 新闻状态下拉、公告类型标签等 | 公共读取；管理员 `dict:manage` |
| `news_attachment` | 编辑新闻弹窗上传/删除；新闻详情下载 | 编辑 `attachment:manage`；公共下载 |
| `search_history` | 新闻检索页最近搜索、热门搜索、清空 | 登录用户 `search:history` |
| `event_participant` | 事件详情关联主体 | 公共读取；编辑 `event:manage` |
| `data_backup_record` | 后台运营管理 → 数据备份，自动写操作日志 | 管理员 `backup:manage` |
| `sys_menu` | 后台菜单树，AdminLayout 按角色动态渲染 | 管理员 `menu:manage` |
| `sys_role_menu` | 菜单与权限 → 角色菜单勾选 | 管理员 `menu:manage` |
| `sys_permission` | 菜单与权限 → 权限列表维护 | 管理员 `permission:manage` |
| `sys_role_permission` | 菜单与权限 → 角色权限勾选；核心接口实时校验 | 管理员 `permission:manage`，无权限 403 |
| `news_version` | 新闻管理 → 版本/附件 → 历史与回滚 | 编辑 `version:read`、`version:rollback` |
| `sensitive_word` | 后台运营管理 → 敏感词；评论与稿件提交校验 | 审核/管理员 `sensitive:manage` |
| `user_points` | 个人中心积分与等级 | 登录角色 `points:read` |
| `points_record` | 个人中心积分明细 | 登录角色 `points:read`，余额与总分一致 |
| `report_record` | 新闻/评论举报；后台运营管理 → 举报处理 | 登录用户举报；审核/管理员 `report:handle` |
| `carousel_banner` | 首页央视式轮播；后台运营管理 → 首页轮播 | 公共读取；管理员 `banner:manage` |
| `ai_task_record` | 后台 AI 调用统计与最近调用记录 | 管理员 `ai:stats` |
| `ai_chat_session` | 前台右下角 AI 助手历史会话 | 登录角色 `chat:use` |
| `ai_chat_message` | AI 助手消息、引用、图表与赞踩 | 登录角色 `chat:use`；游客基础问答不保存 |

## AI 功能

### 功能说明与角色入口

| # | 功能 | 角色入口 | 后端接口 | 截图 |
|---:|---|---|---|---|
| 1 | AI 摘要与要点提取 | EDITOR → 新闻管理 → 编辑弹窗 → AI 编辑助手 | `POST /api/ai/summary`、`POST /api/ai/key-points` | [ai-01-summary-keypoints.png](docs/screenshots/ai/ai-01-summary-keypoints.png) |
| 2 | AI 智能分类与标签推荐 | EDITOR → 新闻管理 → 编辑弹窗；分类与标签 chip 点选采纳 | `POST /api/ai/recommend` | [ai-02-category-tags.png](docs/screenshots/ai/ai-02-category-tags.png) |
| 3 | AI 审核辅助 | REVIEWER → 审核工作台 → 稿件详情 → AI 审核辅助 | `POST /api/ai/review-assist` | [ai-03-review-assist.png](docs/screenshots/ai/ai-03-review-assist.png) |
| 4 | AI 研判报告生成 | ANALYST → 事件详情 → AI 研判报告；支持复制与导出 Markdown | `POST /api/ai/event-report/{eventId}` | [ai-04-event-report.png](docs/screenshots/ai/ai-04-event-report.png) |
| 5 | AI 新闻问答助手 | 全部用户 → 前台右下角悬浮“AI 问答”；游客可用，登录保存历史 | `POST /api/ai/chat`、`POST /api/ai/chat/stream` | [ai-05-chat-assistant.png](docs/screenshots/ai/ai-05-chat-assistant.png) |

所有 AI 按钮和区域统一使用 AI 图标徽标，标注“AI 模型”或“本地模拟”，AI 生成内容统一提示“AI 生成，请人工核实”。编辑、审核、研判功能只向模型或规则引擎提供当前业务数据；问答只检索 `news.status = published` 的新闻，找不到相关信息时明确说明并推荐近期内容，不编造事实。

### 配置方法

在 `backend/src/main/resources/application.yml` 使用环境变量占位，密钥不进入仓库。Docker 部署时在 `deploy/.env` 配置：

```text
AI_ENABLED=true
AI_PROVIDER=deepseek
AI_BASE_URL=https://api.deepseek.com/v1
AI_MODEL=deepseek-chat
AI_API_KEY=替换为本地环境变量中的真实Key
```

通义千问 OpenAI 兼容接口示例：

```text
AI_PROVIDER=qwen
AI_BASE_URL=https://dashscope.aliyuncs.com/compatible-mode/v1
AI_MODEL=qwen-plus
```

### 本地降级说明

- `AI_ENABLED=false`、`AI_API_KEY` 为空、断网、HTTP 非 2xx、模型输出为空或结构化结果解析失败时，自动切换本地规则引擎。
- 本地模式仍执行站内新闻检索、分类/标签词频匹配、敏感词检查、事件时间线与关联主体整理，并返回 `mode = LOCAL_FALLBACK`。
- 每次在线模型尝试、失败和本地降级成功都会写入 `ai_task_record`；后台“AI 调用统计”展示总调用次数、成功率、平均耗时、类型占比和最近记录。
- `deploy/nginx.conf` 对 `/api/` 关闭代理缓冲，AI 问答 `/api/ai/chat/stream` 通过 SSE 事件返回 `meta / delta / done`，前端显示打字机效果。

### 演示步骤

1. 使用 `editor/123456` 登录后台 → 新闻管理 → 编辑草稿 → 点击“AI 生成摘要”“AI 提取要点”“AI 智能分类与标签推荐”，确认字段可编辑、chip 可点选采纳、模式标签和人工核实提示可见。
2. 使用 `reviewer/123456` 登录 → 审核工作台 → 打开待审稿件详情 → 点击“AI 生成建议”，查看风险等级、敏感词、一致性、存疑点与建议审核意见，点击“一键采纳审核意见”可填入驳回意见。
3. 使用 `analyst/123456` 登录 → 事件详情 → 点击“AI 研判报告”，查看背景/进展/各方立场/影响/趋势与引用新闻，使用“复制全文”或“导出 Markdown”。
4. 任意角色或未登录访客打开前台，点击右下角“AI 问答”，选择“看看当前新闻热度排行”或输入“最近有哪些新能源相关新闻？”，查看流式回答、热度条形图、引用新闻卡片、复制、赞踩和历史会话。
5. 使用 `admin/123456` 登录 → AI 调用统计，确认次数、占比、成功率、平均耗时来自 `ai_task_record`。

### AI 功能截图

![AI 摘要与要点](docs/screenshots/ai/ai-01-summary-keypoints.png)

![AI 分类与标签推荐](docs/screenshots/ai/ai-02-category-tags.png)

![AI 审核辅助](docs/screenshots/ai/ai-03-review-assist.png)

![AI 研判报告](docs/screenshots/ai/ai-04-event-report.png)

![AI 新闻问答助手](docs/screenshots/ai/ai-05-chat-assistant.png)

## v1.4 部署升级步骤

### v1.4 补充完善内容

- **账号安全**：`sys_user` 新增 `password_update_time`、`password_strength`；个人中心先展示安全分、等级依据、上次改密/登录 IP/账号状态，再列出三项设置；点“修改”才打开密码弹框，实时提示弱/中/强、两次输入一致性；后端校验旧密码，成功后更新时间并发送 `PASSWORD_CHANGED` 通知。
- **后台菜单图标**：`sys_menu.menu_icon` 存储 `EditPen`、`Document`、`Collection`、`CircleCheck`、`Bell`、`User`、`DataLine`、`Setting` 等语义名；四个后台角色统一渲染 SVG 图标和主题色圆角框。USER 按权限矩阵无后台入口。
- **审核记录与对照**：`review_record` 补充 `submit/resubmit/reviewing/approve/reject/offline` 动作，514 条演示记录覆盖一次通过、1/2/3 次驳回后通过、长期待审、最终驳回和发布后下线；123 条驳回意见逐条不同。新闻管理、审核工作台和个人中心统一使用彩色时间线。审核抽屉改为左右稿件/原文对照、四项核对清单、历史记录和底部固定审核操作区。
- **图片署名**：`news.image_credit` 按信源映射为新华社发、人民网供图、央视新闻截图、经济日报记者摄等；事件封面按内容分配不同署名；全站不再使用旧的统一 AI 配图署名，页脚仅保留“配图为演示配图”的课程声明。
- **事件状态**：`tracking` 15 个、`phase_completed` 5 个、`ended` 4 个、`paused` 1 个；已结束事件填写结束时间，前台支持按四种状态筛选。
- **公告与通知**：公告补齐 10 条完整多段正文和已发布/草稿/已下线状态；个人中心、首页和管理员预览共用全文数据。消息通知先打开详情，驳回显示具体原因与“去修改”，通过显示绿色“已通过”、审核人、审核时间和发布时间。
- **运营与导入**：评论为 10 待审、10 通过、6 驳回；举报 8 条并支持删除内容/警告用户/驳回举报；敏感词 16 条支持启停与维护；反馈 10 条支持详情与回复；三批导入记录使用不同文件名、真实标题、中文状态和具体失败原因。
- **AI 拖动**：悬浮按钮支持指针/触摸拖动、边缘吸附、位置写入 `localStorage`、双击和面板内按钮恢复右下角；聊天面板根据按钮位置自动避让屏幕边界。
- **v1.4.5 细节修复**：AI 问答面板标题栏可拖动并记忆位置，移动端全屏不拖动；个人中心意见反馈改为概览、记录列表、提交弹框和详情弹框；四个后台角色菜单统一 12px 图标文字间距；新闻管理可查看完整内容、2-5 个历史版本快照与差异及附件；事件背景/进展均为 4/3 段专属内容；我的稿件四个状态均先预览再操作；导入报告、评论和后台表格长文本改为点击展开或详情弹框。
- **v1.5 细节修复**：后台事件名称可打开完整详情抽屉，关联新闻跳转后返回可恢复事件详情；所有后台角色顶部增加“回到首页”，后台与主要前台目的地统一提供“返回上一页”；个人中心菜单/稿件标签、运营标签与评论筛选、新闻检索和事件筛选写入查询参数，返回时恢复来源标签、筛选和滚动位置；48 条草稿/待审/驳回/下线新闻封面逐张核对并同步图注署名；运营管理举报、公告、轮播、反馈、敏感词、字典和备份均支持标题查看详情，反馈长内容可单行截断并展开；首页最新评论可点击查看 200 字以上长评论全文并跳转所属新闻。
- **v1.5.2 历史版本**：个人中心和后台列表可点击标题统一为同色同字重，悬停时出现底部下划线；返回上一页从前台内容区移到粘性顶栏右侧，后台顶栏右侧同步固定，滚动任意位置可点；新增右下角回顶按钮，位于 AI 悬浮按钮上方且面板展开时自动避让；研判工作台高度关注事件跳转事件详情，7 类图表明细可查看。新闻、事件和轮播图资产统一重整，新增文件 `news-165.webp` 至 `news-212.webp`、`event-001.webp` 至 `event-025.webp`、`banner-001.webp` 至 `banner-008.webp`，245 个图片引用、路径和 MD5 全部唯一；该版本图片已在 v1.6.4 全量替换为 Pexels 实拍照片。修复 AI 问答面板打开时 scoped CSS 误将 `body.ai-chat-open` 整体透明度设为零导致的全站白屏。
- **全量图片复核整改**：逐张打开 245 张原文件，替换 30 张存在畸形手、变形脸、多指、肢体扭曲、物种/器械错误、几何错乱或图文不符的问题图片；`image_credit` 按信源与题材保持多样化，页面不再出现“AI 生成”署名。更新全量 MD5 清单及更换前后对照清单；旧库追加执行 `sql/upgrade-v152-media-audit.sql`。
- **v1.6.4 真实照片与灯箱**：245 个配图引用位均为真实照片（1280×720 WebP，235 张唯一图片）；按地点、主体和场景逐张复核后，本轮再次更换 39 个不对题引用位，31 个改用 Pexels 精确场景实拍，8 个引用位采用 5 张官方权威实拍。删除旧 AI 文件、未引用分类/头部图和历史补图；8 条首页轮播图与对应新闻封面共用同一路径和同一张照片，后台保存轮播时由服务端强制同步关联新闻标题与封面；`news` 新增 `content_image_caption`、`content_image_credit` 并同步 `schema.sql`、`seed.sql`、`upgrade-v164-real-photos.sql`。新闻详情页图片支持灯箱放大、拖动、左右切换、键盘控制、关闭返回和移动端双指缩放。旧库执行 `sql/upgrade-v164-real-photos.sql` 后再执行最新 `sql/seed.sql`，历史媒体脚本不要在其后重复执行。

### 1. 确认当前数据库连接

本项目本机运行环境为 Docker Compose：MySQL 8.0 容器名为 `news-event-mysql`，数据库为 `news_event`，只暴露在 `news-event-net` 内部网络，不向宿主机开放 3306。后端容器通过 `DB_URL=jdbc:mysql://mysql:3306/news_event...` 连接。可用以下命令确认：

```powershell
docker ps --format "table {{.Names}}\t{{.Image}}\t{{.Status}}\t{{.Ports}}"
docker exec -e MYSQL_PWD=$env:MYSQL_APP_PASSWORD news-event-mysql mysql -unews_app news_event -e "SELECT status,COUNT(*) FROM news GROUP BY status;"
```

升级前建议备份：

```powershell
docker exec news-event-mysql mysqldump -uroot -p<root密码> --default-character-set=utf8mb4 --single-transaction news_event > backups\news_event_pre_v14.sql
```

### 2. 执行已有数据库升级脚本（可重复执行）

按顺序把 v1.3、v1.3.1、v1.4 结构与数据同步到正在运行的 `news_event`：

```powershell
docker cp sql\upgrade-v13.sql news-event-mysql:/tmp/upgrade-v13.sql
docker cp sql\upgrade-v13-1.sql news-event-mysql:/tmp/upgrade-v13-1.sql
docker cp sql\upgrade-v13-1-data.sql news-event-mysql:/tmp/upgrade-v13-1-data.sql
docker cp sql\upgrade-v14.sql news-event-mysql:/tmp/upgrade-v14.sql
docker cp sql\upgrade-v14-data.sql news-event-mysql:/tmp/upgrade-v14-data.sql
docker cp sql\upgrade-v14-enhance.sql news-event-mysql:/tmp/upgrade-v14-enhance.sql
docker cp sql\upgrade-v14-polish.sql news-event-mysql:/tmp/upgrade-v14-polish.sql
docker cp sql\upgrade-v15-polish.sql news-event-mysql:/tmp/upgrade-v15-polish.sql
docker cp sql\upgrade-v151-media.sql news-event-mysql:/tmp/upgrade-v151-media.sql
docker cp sql\upgrade-v152-media-audit.sql news-event-mysql:/tmp/upgrade-v152-media-audit.sql
docker cp sql\upgrade-v164-real-photos.sql news-event-mysql:/tmp/upgrade-v164-real-photos.sql
docker cp sql\seed.sql news-event-mysql:/tmp/seed.sql

docker exec -e MYSQL_PWD=$env:MYSQL_ROOT_PASSWORD news-event-mysql mysql -uroot --default-character-set=utf8mb4 -e "source /tmp/upgrade-v13.sql;"
docker exec -e MYSQL_PWD=$env:MYSQL_ROOT_PASSWORD news-event-mysql mysql -uroot --default-character-set=utf8mb4 -e "source /tmp/upgrade-v13-1.sql;"
docker exec -e MYSQL_PWD=$env:MYSQL_ROOT_PASSWORD news-event-mysql mysql -uroot --default-character-set=utf8mb4 -e "source /tmp/upgrade-v13-1-data.sql;"
docker exec -e MYSQL_PWD=$env:MYSQL_ROOT_PASSWORD news-event-mysql mysql -uroot --default-character-set=utf8mb4 -e "source /tmp/upgrade-v14.sql;"
docker exec -e MYSQL_PWD=$env:MYSQL_ROOT_PASSWORD news-event-mysql mysql -uroot --default-character-set=utf8mb4 -e "source /tmp/upgrade-v14-data.sql;"
docker exec -e MYSQL_PWD=$env:MYSQL_ROOT_PASSWORD news-event-mysql mysql -uroot --default-character-set=utf8mb4 -e "source /tmp/upgrade-v14-enhance.sql;"
docker exec -e MYSQL_PWD=$env:MYSQL_ROOT_PASSWORD news-event-mysql mysql -uroot --default-character-set=utf8mb4 -e "source /tmp/upgrade-v14-polish.sql;"
docker exec -e MYSQL_PWD=$env:MYSQL_ROOT_PASSWORD news-event-mysql mysql -uroot --default-character-set=utf8mb4 -e "source /tmp/upgrade-v15-polish.sql;"
docker exec -e MYSQL_PWD=$env:MYSQL_ROOT_PASSWORD news-event-mysql mysql -uroot --default-character-set=utf8mb4 -e "source /tmp/upgrade-v151-media.sql;"
docker exec -e MYSQL_PWD=$env:MYSQL_ROOT_PASSWORD news-event-mysql mysql -uroot --default-character-set=utf8mb4 -e "source /tmp/upgrade-v152-media-audit.sql;"
docker exec -e MYSQL_PWD=$env:MYSQL_ROOT_PASSWORD news-event-mysql mysql -uroot --default-character-set=utf8mb4 -e "source /tmp/upgrade-v164-real-photos.sql;"
docker exec -e MYSQL_PWD=$env:MYSQL_ROOT_PASSWORD news-event-mysql mysql -uroot --default-character-set=utf8mb4 -e "source /tmp/seed.sql;"
```

本机使用 PowerShell 时，可从 `deploy/.env` 读取 `MYSQL_APP_PASSWORD`、`MYSQL_ROOT_PASSWORD`，不要把真实密码写入脚本或提交仓库。全新环境直接执行 `schema.sql` + `seed.sql` 即可得到 v1.6.4 的 40 张表、245 张实拍配图与演示数据；已有数据库执行 `upgrade-v164-real-photos.sql` 后再执行最新 `seed.sql`。

### 3. 验证数据库

```sql
SELECT COUNT(*) AS table_count
FROM information_schema.tables
WHERE table_schema = 'news_event';

SELECT status, COUNT(*) FROM news GROUP BY status;

SELECT COUNT(*) AS published_count,
       COUNT(DISTINCT cover_image) AS unique_cover_count
FROM news WHERE status = 'published';
```

预期结果：`table_count = 40`；状态为 `published 82`、`offline 30`、`pending 7`、`draft 7`、`rejected 4`；已发布新闻数与唯一封面数均为 82，旧分类图在已发布新闻中为 0 条。

### 4. 构建并重建镜像

```powershell
cd backend
mvn clean package -DskipTests
cd ..\frontend
npm run build
cd ..
docker compose -f deploy/docker-compose.yml up -d --build
```

后端新增 `backend_uploads`、`backend_backups` 两个持久卷，分别保存新闻附件和逻辑备份文件；Nginx 已关闭 `/api/` 代理缓冲以支持 AI SSE。升级完成后访问 `http://localhost:18080`，强制刷新并确认页脚与个人中心显示 `v1.5.2`。

## v1.4 验收截图

### 导航与页面

- [1920 宽度导航与首页首屏](docs/screenshots/v14/v14-nav-1920.png)：12 个栏目完整显示，站名靠左，登录/用户操作靠右。
- [1366 宽度导航与首页首屏](docs/screenshots/v14/v14-nav-1366.png)：体育、生态、事件追踪均完整可见。
- [首页全页](docs/screenshots/v14/v14-home.png)：央视式 8 条轮播、要闻、数据概览、9 个分类板块、事件、热度 Top10、公告、最新评论、热门标签、友情链接。
- [生态分类专题页](docs/screenshots/v14/v14-category-ecology.png)：分类主题色、头条、最新聚焦、深度报道、关联事件、频道概览图表、标签云和时间线。
- [新闻详情页](docs/screenshots/v14/v14-news-detail.png)：摘要、要点、正文、点赞、分享、举报、附件、评论区、相关推荐。
- [事件详情页](docs/screenshots/v14/v14-event-detail.png)：事件背景、时间线、关联主体、信源分布、关联新闻和相关事件。
- [研判分析大屏](docs/screenshots/v14/v14-analytics.png)：深色数据大屏、地理态势地图、类型饼图、柱状图、趋势图、信源与关注级别图、标签 Top10。
- [个人中心积分与等级](docs/screenshots/v14/v14-profile-points.png)：积分总分、等级进度与逐笔积分明细。
- [后台 AI 调用统计](docs/screenshots/v14/v14-admin-ai-stats.png)：调用次数、占比、成功率、平均耗时、任务类型图和最近记录。
- [后台运营管理](docs/screenshots/v14/v14-admin-operations.png) / [菜单与权限](docs/screenshots/v14/v14-admin-access.png)。

### AI 功能截图

见上方 [AI 功能截图](#ai-功能截图)，全部位于 `docs/screenshots/ai/`：

- `ai-01-summary-keypoints.png`
- `ai-02-category-tags.png`
- `ai-03-review-assist.png`
- `ai-04-event-report.png`
- `ai-05-chat-assistant.png`

### v1.4 补充完善截图

账号安全（`docs/screenshots/v14-enhance/`）：

- [普通用户账号安全概览](docs/screenshots/v14-enhance/security-user-overview.png)
- [修改密码弹框](docs/screenshots/v14-enhance/security-password-dialog.png)
- [登录记录展开](docs/screenshots/v14-enhance/security-login-records.png)

后台菜单图标：`menu-editor.png`、`menu-reviewer.png`、`menu-admin.png`、`menu-analyst.png`。

审核与运营：`editor-review-timeline.png`、`reviewer-my-records.png`、`reviewer-comparison-drawer.png`、`ops-comments.png`、`ops-report-detail.png`、`ops-sensitive.png`、`ops-announcements.png`、`ops-feedback-detail.png`。

其他：`notification-rejected-detail.png`、`notification-approved-detail.png`、`profile-announcement-detail.png`、`profile-import-report.png`、`admin-events-statuses.png`、`front-events-ended-filter.png`、`ai-button-left-bottom.png`、`ai-button-right-top-refreshed.png`、`ai-panel-follows-button.png`。

## v1.4 验证结果

| 项目 | 结果 |
|---|---|
| 后端构建 | `mvn clean package -DskipTests` 通过，40 个 Entity、40 个 Mapper、23 张新表均有独立 Service 与 Controller |
| 前端构建 | `npm run build` 通过 |
| Docker 镜像 | 后端、前端镜像已重建并启动，`http://localhost:18080` 可访问 |
| 运行数据库 | 容器 `news-event-mysql` / `news_event`：40 张表、40 个实体类；状态 `82/30/7/7/4`；82 个已发布封面全部唯一 |
| 公共接口 | 首页返回角标 8、热度 Top10、最新评论 6、公告 5、轮播 8；`/news?frontOnly=true` 返回 82 条且 82 个唯一封面 |
| 新表接口 | 评论、点赞、时间线、主体、公告、反馈、字典、附件上传下载、搜索历史、备份、举报、版本、回滚、敏感词、积分、轮播、菜单与权限、AI 会话均已实测 |
| 权限校验 | EDITOR/USER 访问备份接口 403；EDITOR 访问 AI 审核辅助 403；五角色菜单树按 `sys_role_menu` 返回不同结果 |
| AI 降级 | 无 Key 环境下摘要、要点、分类标签推荐、审核辅助、研判报告、问答与 SSE 流式均返回 `LOCAL_FALLBACK`；问答引用来源 5 条、游客不保存会话、登录用户保存会话 |
| 附件清理 | 上传附件后可下载（HTTP 200），删除草稿新闻后 `news`、`news_attachment`、`news_version` 关联数据均为 0 |
| 积分一致性 | `user_points.total_points` 与最新 `points_record.balance_after` 一致 |
| 截图 | v1.4 主页面 11 张 + AI 功能 5 张均通过无头 Chrome 实际打开并人工查看 |

### 尚未验证或需说明

- 未配置真实大模型 API Key，因此真实在线模型调用未做线上验收；本地降级模式已完整验证。配置 `AI_ENABLED=true` 与 `AI_API_KEY` 后可切换到模型模式。
- 对话中未收到独立上传的 `news-037` 新图文件，当前使用仓库内本地绘制脚本 `scripts/generate-news-037.mjs` 生成同名“喷灌机与滴灌农田”示意图并保持文件名不变；如需使用正式照片，覆盖 `frontend/public/images/demo/news-037.webp` 后重新执行 `npm run build` 并重建前端镜像即可。
- 没有自动执行 `git push`，等待人工确认后再提交或推送。

## 说明与限制

- 本项目的新闻标题、摘要、详细内容和图片均为课程演示内容；图片明确标注“演示配图”。
- 原文链接使用真实信源主页加演示定位片段，无法核实具体报道时不编造具体文章 URL；详情页原文入口仅供演示。
- 种子数据中的国际主题保留了红海、加沙等中东内容，但整体占比控制在约 20%。
- 本机演示库如果保留手工新闻 13、测试用户等额外数据，不会影响全新 `schema.sql` + `seed.sql` 的标准统计；升级和 seed 不删除这些数据。
- 当前前端依赖为 Node 22.18+ / 24.12+；手册的 Node 18.18.2 基线未强行降级，避免破坏已验证的 Vite/Vue Router/Pinia 构建。
- 没有自动向远程仓库 push；提交前请自行检查本地 diff 与数据备份。

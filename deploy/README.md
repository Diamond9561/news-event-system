# Docker 与 Nginx 部署说明

本说明对应开发实施手册第 11 步。部署采用：

- MySQL 8.0 容器：只在内网提供 3306 端口，不向宿主机暴露。
- Spring Boot 后端容器：JDK 17 运行 JAR，内部端口 8081。
- Nginx 前端容器：托管 `frontend/dist`，将 `/api/` 反向代理到 `backend:8081`。
- Docker 自定义网络：`news-event-net`，容器之间通过服务名访问。

## 目录

```text
deploy/
├─ Dockerfile.backend    # JDK 17 运行后端 JAR
├─ Dockerfile.frontend   # Nginx 托管前端 dist
├─ nginx.conf            # SPA history fallback + /api/ 反向代理
├─ docker-compose.yml    # mysql / backend / frontend 编排
├─ .env.example          # 环境变量样例
└─ README.md             # 本说明
```

## 一、本地构建

### 1. 后端打包

```powershell
cd backend
.\mvnw clean package -DskipTests
cd ..
```

生成：`backend/target/news-event-backend-1.0.0.jar`

### 2. 前端构建

```powershell
cd frontend
npm install
npm run build
cd ..
```

生成：`frontend/dist`

当前项目依赖 Node 22.18+ 或 24.12+；构建环境请使用 Node 22 或 24。

## 二、配置环境变量

```powershell
Copy-Item deploy\.env.example deploy\.env
```

编辑 `deploy/.env`：

```text
MYSQL_ROOT_PASSWORD=替换为数据库 root 密码
MYSQL_APP_PASSWORD=替换为应用数据库用户密码
JWT_SECRET=替换为至少 32 字符的随机密钥
FRONTEND_PORT=8080
```

Compose 会把 `MYSQL_APP_PASSWORD` 同时用于 MySQL 应用账号和后端数据库连接，把 `JWT_SECRET` 注入后端。`backend/src/main/resources/application.yml` 中保留的数据库密码和 JWT 密钥默认值只用于本地开发，Docker 启动时由环境变量覆盖。

## 三、启动容器

在项目根目录执行：

```powershell
docker compose -f deploy/docker-compose.yml up -d --build
```

如果使用旧版 Compose 命令，也可以使用：

```powershell
docker-compose -f deploy/docker-compose.yml up -d --build
```

查看状态和日志：

```powershell
docker compose -f deploy/docker-compose.yml ps
docker compose -f deploy/docker-compose.yml logs -f backend
```

停止并移除容器（保留数据库卷）：

```powershell
docker compose -f deploy/docker-compose.yml down
```

## 四、访问方式

示例默认端口为 8080；当前本机 `deploy/.env` 使用 `FRONTEND_PORT=18080`，访问：

```text
http://localhost:18080
```

如果本机端口已被占用，可以在 `deploy/.env` 中修改 `FRONTEND_PORT`。

API 经 Nginx 代理访问（以下以当前 `18080` 为例）：

```text
http://localhost:18080/api/hello
http://localhost:18080/api/auth/login
```

验证反向代理和路由：

```powershell
curl.exe http://localhost:18080/
curl.exe -I http://localhost:18080/news/1
curl.exe http://localhost:18080/api/hello
```

`/news/1` 的 `try_files` 规则会返回前端 `index.html`，即使刷新前端子路由也不会由 Nginx 返回 404。

## 五、容器网络说明

- 三个容器都在自定义桥接网络 `news-event-net` 中。
- 后端通过 `DB_URL` 中的主机名 `mysql` 访问数据库。
- 前端 Nginx 通过 `proxy_pass http://backend:8081/api/` 访问后端。
- MySQL 容器只暴露在容器网络内，宿主机无法直接连接 3306。
- 首次创建 `mysql_data` 卷时，MySQL 会自动执行 `sql/schema.sql` 和 `sql/seed.sql`。
- 已有 v1.3（commit 326ac71）数据卷升级到 v1.3.1 修复版时，不要直接删除数据卷。将结构、数据和种子脚本复制到 MySQL 容器并执行：

  ```powershell
  docker cp sql\upgrade-v13-1.sql news-event-mysql:/tmp/upgrade-v13-1.sql
  docker cp sql\upgrade-v13-1-data.sql news-event-mysql:/tmp/upgrade-v13-1-data.sql
  docker cp sql\seed.sql news-event-mysql:/tmp/seed.sql
  docker exec news-event-mysql mysql -uroot -p<root密码> --default-character-set=utf8mb4 -e "source /tmp/upgrade-v13-1.sql;"
  docker exec news-event-mysql mysql -uroot -p<root密码> --default-character-set=utf8mb4 -e "source /tmp/upgrade-v13-1-data.sql;"
  docker exec news-event-mysql mysql -uroot -p<root密码> --default-character-set=utf8mb4 -e "source /tmp/seed.sql;"
  ```

  `upgrade-v13-1.sql` 增加用户资料字段、`news.submit_time`、日志结果/IP 和登录结果字段；`upgrade-v13-1-data.sql` 完成配图互换、事实年份与发布时间对齐、角色个人中心种子补齐；`seed.sql` 使用固定主键和 `REPLACE INTO` 更新演示数据，可重复执行，不删除手工新闻等非种子数据。

- 如果数据卷还是 v1.2，先执行 `sql/upgrade-v13.sql`，再执行上面的 v1.3.1 升级命令。如果数据卷还是 v1.1 或更早，再先按以下顺序补齐结构，然后执行 v1.3/v1.3.1：

  ```powershell
  docker cp sql\upgrade-category.sql news-event-mysql:/tmp/upgrade-category.sql
  docker cp sql\upgrade-news-content.sql news-event-mysql:/tmp/upgrade-news-content.sql
  docker cp sql\upgrade-china-positioning.sql news-event-mysql:/tmp/upgrade-china-positioning.sql
  docker exec news-event-mysql mysql -uroot -p<root密码> --default-character-set=utf8mb4 -e "source /tmp/upgrade-category.sql;"
  docker exec news-event-mysql mysql -uroot -p<root密码> --default-character-set=utf8mb4 -e "source /tmp/upgrade-news-content.sql;"
  docker exec news-event-mysql mysql -uroot -p<root密码> --default-character-set=utf8mb4 -e "source /tmp/upgrade-china-positioning.sql;"
  ```

  `upgrade-category.sql` 和 `upgrade-news-content.sql` 分别只应对尚未包含分类表/分类列、内容与图片字段的数据库执行一次；`upgrade-china-positioning.sql` 使用固定主键 upsert 更新演示数据；`seed.sql` 可重复执行。如果数据库早于 v1.1，先执行历史脚本 `upgrade-content-fields.sql`（增加 `event.description`、`event.latest_progress`、`news.key_points`）。

- 升级后必须重建前端镜像并清缓存，否则会继续看到旧版 `/profile` 页面。完整顺序：

  ```powershell
  cd backend
  .\mvnw clean package -DskipTests
  cd ..\frontend
  npm install
  npm run build
  cd ..
  docker compose -f deploy/docker-compose.yml up -d --build
  ```

  如果怀疑 Docker 层缓存，先执行 `docker compose -f deploy/docker-compose.yml build --no-cache frontend backend`，再 `up -d`。Nginx 已对 `index.html` 设置 `Cache-Control: no-store`，但仍建议浏览器 Ctrl+F5 强制刷新。以页面页脚出现 `v1.3.1` 和 `editor` 个人中心出现 7 个菜单为准。
- 如果确认要清空重建，删除数据卷前先备份，删除卷会丢失数据库内数据。

## 六、安全与上线注意

- 上线前必须修改 `MYSQL_ROOT_PASSWORD`、`MYSQL_APP_PASSWORD` 和 `JWT_SECRET`，不要使用样例值。
- 不要把 `deploy/.env` 提交到代码仓库。
- 公网部署时只开放 SSH、80、443，不开放 MySQL 3306。
- 配置 HTTPS 时，可在 Nginx 前增加证书配置，或使用云服务器/网关的 HTTPS 终止。
- 后端应用本身未实现短信、验证码、Redis、消息队列等课程手册之外的技术。

## 七、v1.4 升级与部署

v1.4 在 v1.3.1 基础上新增 23 张表、页面全宽改造、图片去重与 5 项 AI 功能。已有 Docker 数据卷不要删除，按以下顺序升级。

### 1. 备份当前库

```powershell
New-Item -ItemType Directory -Force backups | Out-Null
docker exec news-event-mysql mysqldump -uroot -p<root密码> --default-character-set=utf8mb4 --single-transaction news_event > backups\news_event_pre_v14.sql
```

### 2. 执行升级脚本

```powershell
$files = @('upgrade-v13.sql','upgrade-v13-1.sql','upgrade-v13-1-data.sql','upgrade-v14.sql','upgrade-v14-data.sql','upgrade-v14-enhance.sql','upgrade-v14-polish.sql','upgrade-v15-polish.sql','upgrade-v151-media.sql','upgrade-v152-media-audit.sql','upgrade-v164-real-photos.sql','seed.sql')
foreach ($file in $files) {
  docker cp "sql\$file" "news-event-mysql:/tmp/$file"
  docker exec news-event-mysql mysql -uroot -p<root密码> --default-character-set=utf8mb4 -e "source /tmp/$file;"
}
```

`upgrade-v14.sql` 创建 18-40 号新表并补充 `news.view_count`；`upgrade-v14-data.sql` 写入新表演示数据并校验积分余额；`upgrade-v14-enhance.sql` 补充账号安全字段、完整审核链、事件多状态、公告全文、图片署名、评论/举报/敏感词/反馈/导入报告等数据；`upgrade-v14-polish.sql` 同步 514 条多样化审核记录、393 条新闻版本、18 个附件和 25 个事件的长背景/进展；`upgrade-v15-polish.sql` 同步 48 条非已发布新闻配图、两条 200 字以上首页长评论和两条长反馈；`upgrade-v151-media.sql` 与 `upgrade-v152-media-audit.sql` 是历史媒体整改脚本；`upgrade-v164-real-photos.sql` 增加独立正文图注/署名并同步 245 张 Pexels 真实照片的图注与署名；最新 `seed.sql` 已同步全部补充数据，可重复执行。不要在 v1.6.4 迁移和最新 `seed.sql` 之后再次执行历史媒体脚本。

### 3. AI 环境变量

在 `deploy/.env` 中配置（不填 Key 或 `AI_ENABLED=false` 时自动本地模拟）：

```text
AI_ENABLED=false
AI_PROVIDER=deepseek
AI_BASE_URL=https://api.deepseek.com/v1
AI_MODEL=deepseek-chat
AI_API_KEY=
```

通义千问兼容接口可改为：

```text
AI_PROVIDER=qwen
AI_BASE_URL=https://dashscope.aliyuncs.com/compatible-mode/v1
AI_MODEL=qwen-plus
```

### 4. 重建镜像

```powershell
cd backend
mvn clean package -DskipTests
cd ..\frontend
npm run build
cd ..
docker compose -f deploy/docker-compose.yml up -d --build
```

v1.4 Compose 自动创建 `backend_uploads`、`backend_backups` 持久卷；Nginx 对 `/api/` 关闭缓冲，用于 AI SSE 流式回答。

### 5. 升级验收

```powershell
docker exec news-event-mysql mysql -uroot -p<root密码> -N news_event -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='news_event'; SELECT status,COUNT(*) FROM news GROUP BY status; SELECT COUNT(DISTINCT cover_image),COUNT(*) FROM news WHERE status='published';"
```

预期：表数量 40；新闻状态 `published 82 / offline 30 / pending 7 / draft 7 / rejected 4`；已发布新闻 82 条、唯一封面 82 张。访问 `http://localhost:18080`，页脚与个人中心版本号为 `v1.5.2`，后台可见“运营管理”“菜单与权限”“AI 调用统计”。

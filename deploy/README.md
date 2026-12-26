# 国际新闻事件管理系统部署与上线说明

系统使用三个容器运行：

- `mysql`：MySQL 8.0，仅在 Compose 内网提供 3306 端口。
- `backend`：Spring Boot + JDK 17，容器内监听 8081。
- `frontend`：Nginx 托管 Vue 构建产物，并把 `/api/` 反向代理到后端。

后端和前端镜像均为多阶段构建。Docker 构建阶段负责 Maven 打包与 Vite 构建，服务器和本地都不需要预先安装 Java、Maven 或 Node，也不需要先生成 `backend/target`、`frontend/dist`。

## 一、本地一键构建启动

环境要求：Git、Docker Engine、Docker Compose 插件。首次使用时准备环境变量文件：

```powershell
if (-not (Test-Path deploy/.env)) { Copy-Item deploy/.env.example deploy/.env }
notepad deploy/.env
```

在项目根目录执行：

```powershell
docker compose -f deploy/docker-compose.yml up -d --build
docker compose -f deploy/docker-compose.yml ps
docker compose -f deploy/docker-compose.yml logs --tail=200 backend
```

页面端口由 `deploy/.env` 的 `FRONTEND_PORT` 决定；本机当前可使用 `18080`，`.env.example` 的默认样例为 `8080`。启动后验证：

```powershell
curl.exe -sS -o NUL -w "home=%{http_code}`n" http://localhost:18080/
curl.exe -sS -o NUL -w "spa=%{http_code}`n" http://localhost:18080/news/1
curl.exe -sS http://localhost:18080/api/hello
```

预期首页和 `/news/1` 均返回 200，`/api/hello` 返回后端结果。`/api/` 代理已关闭缓冲，AI SSE 回答可以流式返回。

手工执行 `mvnw clean package` 和 `npm run build` 仅用于脱离 Docker 的开发调试，不是 Compose 构建的前置条件。

## 二、云服务器准备

建议配置为 2 核 4G、Ubuntu 22.04/24.04 LTS、3–5 Mbps 带宽。安全组或云防火墙只放行：

- `22/TCP`：SSH。
- `80/TCP`：HTTP。
- `443/TCP`：使用 HTTPS 时放行。

不要放行 `3306` 和 `8081`。Compose 只把前端容器的 80 映射到宿主机，MySQL 和后端仅位于 `news-event-net` 容器网络。

以下命令以 Ubuntu 官方 Docker 软件源安装 Docker Engine 和 Compose 插件。本说明统一使用普通用户操作仓库文件、`sudo` 执行 Docker 命令，因此不需要把当前用户加入 `docker` 组：

```bash
sudo apt-get update
sudo apt-get install -y ca-certificates curl
sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "${UBUNTU_CODENAME:-$VERSION_CODENAME}") stable" | sudo tee /etc/apt/sources.list.d/docker.list > /dev/null
sudo apt-get update
sudo apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
docker --version
docker compose version
```

`docker compose version` 能输出版本号即可继续。

## 三、Linux 服务器部署

### 1. 获取已验收版本

使用已经完成验收的标签或提交号，不要直接部署仍在修改中的中间版本：

```bash
git clone <仓库地址> news-event-system
cd news-event-system
git checkout <已验收标签或提交号>
git rev-parse HEAD
```

记录最后一条命令输出的完整提交号，作为本次部署版本。

### 2. 配置 `deploy/.env`

```bash
cp deploy/.env.example deploy/.env
chmod 600 deploy/.env
nano deploy/.env
```

逐项配置以下内容，真实值只保存在服务器，不提交到 Git：

- `MYSQL_ROOT_PASSWORD`：数据库 root 强密码，不能沿用样例值。
- `MYSQL_APP_PASSWORD`：应用数据库用户强密码，不能沿用样例值；Compose 会同时用于 MySQL 应用账号和后端连接。
- `JWT_SECRET`：至少 32 字符的随机串，可用 `openssl rand -hex 32` 生成。
- `FRONTEND_PORT=80`：直接通过服务器 IP 访问。若 80 已被占用，可改用 `18080`，同时要在安全组放行该端口。
- AI 配置：有 DeepSeek Key 时设置 `AI_ENABLED=true`、`AI_PROVIDER=deepseek`、`AI_BASE_URL=https://api.deepseek.com/v1`、`AI_MODEL=deepseek-chat`、`AI_API_KEY=<Key>`。没有 Key 时保持 `AI_ENABLED=false` 且 `AI_API_KEY=` 为空，系统使用本地规则模拟，演示功能不会中断。

修改 AI 环境变量后需要重新创建后端容器：

```bash
sudo docker compose -f deploy/docker-compose.yml up -d --force-recreate backend
```

### 3. 构建并启动

在项目根目录执行：

```bash
sudo docker compose -f deploy/docker-compose.yml up -d --build
sudo docker compose -f deploy/docker-compose.yml ps
sudo docker compose -f deploy/docker-compose.yml logs --tail=200 backend
```

多阶段构建会自行完成 Maven 与 npm 构建。预期 `mysql` 为 `running (healthy)`，`backend` 和 `frontend` 为 `running`；后端最近日志没有启动异常、数据库连接异常或反复重启。

### 4. 首次初始化与数据卷

全新服务器第一次启动时，MySQL 仅在 `mysql_data` 卷首次创建时自动执行：

1. `sql/schema.sql`
2. `sql/seed.sql`

初始化完成后应直接包含 40 张表，新闻状态为 `published 82 / offline 30 / pending 7 / draft 7 / rejected 4`。全新环境不需要执行任何 upgrade 脚本。

初始化脚本不会在已有数据卷上重复执行。日常更新只重建镜像，不要删除 `mysql_data` 卷；`docker compose down -v`、`docker volume rm` 或手工删除卷都会清库，执行前必须先备份。

## 四、上线验收

以下项目全部通过后再对外交付。截图统一保存到部署验收记录中，文件名可参考 `01-home.png` 至 `06-mobile-public.png`，最终报告同时记录服务器 IP/域名、版本提交号、Docker 版本、系统版本和执行时间。

### 1. 首页与导航

浏览器打开 `http://<服务器IP>`（配置域名后使用域名）。确认：

- 顶部导航为全宽布局，12 个栏目完整显示。
- 央视式轮播正常展示、切换。
- AI 问答悬浮按钮可见、可打开。

留存桌面端首页截图。

### 2. 新闻资讯页

打开新闻资讯页，确认页面显示“共 82 条”，抽查并核对封面和正文图片无重复。数据库辅助核对：

```bash
sudo docker compose -f deploy/docker-compose.yml exec -T mysql sh -c 'export MYSQL_PWD="$MYSQL_ROOT_PASSWORD"; exec mysql -uroot --default-character-set=utf8mb4 news_event -e "SELECT COUNT(*) AS published_total, COUNT(DISTINCT cover_image) AS unique_covers, COUNT(DISTINCT content_image) AS unique_content_images FROM news WHERE status = \"published\";"'
```

预期 `published_total=82`，已发布新闻唯一封面数为 82；如验收同时要求正文配图唯一，`unique_content_images` 也应为 82。页面显示和实际图片仍需人工查看确认。

### 3. SQL 数据校验

```bash
sudo docker compose -f deploy/docker-compose.yml exec -T mysql sh -c 'export MYSQL_PWD="$MYSQL_ROOT_PASSWORD"; exec mysql -uroot --default-character-set=utf8mb4 news_event -e "SELECT COUNT(*) AS table_count FROM information_schema.tables WHERE table_schema = \"news_event\"; SELECT status, COUNT(*) AS total FROM news GROUP BY status ORDER BY FIELD(status, \"published\", \"offline\", \"pending\", \"draft\", \"rejected\");"'
```

预期：`table_count=40`；状态分别为 `published 82`、`offline 30`、`pending 7`、`draft 7`、`rejected 4`。留存完整命令和输出。

### 4. 五种角色与 AI 问答

演示账号为 `admin`、`editor`、`reviewer`、`analyst`、`user`，初始演示密码均为 `123456`。逐个登录并核对个人中心：

- 编辑：角色专属板块为 7 个，包括个人信息、我的稿件、我的导入记录、消息通知、个人采编统计、账号安全、我的收藏事件。
- 管理员：角色专属板块为 5 个，包括个人信息、账号安全、我的操作记录、消息通知、管理概览。
- 审核：角色专属板块为 7 个，包括个人信息、我的待办、我的审核记录、审核统计、消息通知、账号安全、我的收藏事件。
- 分析员：角色专属板块为 6 个，包括个人信息、我的关注、消息通知、个人研判统计、账号安全、我的收藏事件。
- 普通用户：包含个人信息、观看历史、我的关注新闻、我的收藏事件、推荐新闻、账号安全等板块。

上述 7/5/7/6 是原角色板块验收口径。当前版本还增加了积分与等级、意见反馈、系统公告等公共板块，所以页面左侧实际可见总菜单数会高于角色专属板块数；验收时应确认原有角色板块全部存在且新增公共板块数据正常。

五类账号分别打开 AI 问答，确认能返回答案并列出引用来源；从返回模式说明中记录当前为真实 AI 模型还是本地模拟。

### 5. SPA 子路由与 API 反代

```bash
curl -sS -o /dev/null -w 'home=%{http_code}\n' http://127.0.0.1/
curl -sS -o /dev/null -w 'spa=%{http_code}\n' http://127.0.0.1/news/1
curl -sS -w '\napi=%{http_code}\n' http://127.0.0.1/api/hello
```

如果 `FRONTEND_PORT` 改为 `18080`，把地址中的端口同步改为 `http://127.0.0.1:18080`。预期 `/`、`/news/1`、`/api/hello` 均返回 200；刷新 `/news/1` 不会出现 Nginx 404。

### 6. 公网与移动网络验收

断开服务器本机访问，使用另一台电脑以及手机移动流量访问公网 IP 或域名，确认首页、新闻详情、登录和 AI 问答可正常使用。手机端留存一张包含完整浏览器地址栏的截图。

建议的交付证据表：

| 验收项 | 实际结果 | 证据 |
| --- | --- | --- |
| 首页 12 栏目、轮播、AI 按钮 | 待上线填写 | `01-home.png` |
| 新闻资讯 82 条、图片核对 | 待上线填写 | `02-news-list.png` |
| 表数量与新闻状态 SQL | 待上线填写 | 数据库命令输出 |
| 五类角色与 AI 引用来源 | 待上线填写 | 各角色页面及 AI 截图 |
| SPA 子路由与反代 | 待上线填写 | `curl` 输出 |
| 另一设备/移动网络 | 待上线填写 | `06-mobile-public.png` |

## 五、安全、备份与更新

### 1. 文件与账号安全

- `deploy/.env` 必须保持 `chmod 600`，不能提交 GitHub。
- 安全组不开放 3306、8081，后端端口只经 Nginx 反代。
- 课程演示环境保留 `admin/editor/reviewer/analyst/user` 的演示账号和初始密码，方便验收；正式环境必须修改全部默认密码，尤其要首先修改 `admin`。改密后不要把新密码写进仓库。
- 定期把 `backups/` 中的数据库文件复制到服务器之外的安全存储，并检查备份文件非空、可读。

### 2. 数据库备份

以下命令在项目根目录执行，使用运行中的 MySQL 容器内环境变量，文件名带服务器日期时间：

```bash
mkdir -p backups
sudo docker compose -f deploy/docker-compose.yml exec -T mysql sh -c 'export MYSQL_PWD="$MYSQL_ROOT_PASSWORD"; exec mysqldump -uroot --default-character-set=utf8mb4 --single-transaction --routines --triggers news_event' > "backups/news_event_$(date +%Y%m%d_%H%M%S).sql"
ls -lh backups/
```

恢复前先确认目标备份文件非空，并尽量暂停写入：

```bash
sudo docker compose -f deploy/docker-compose.yml stop frontend backend
sudo docker compose -f deploy/docker-compose.yml exec -T mysql sh -c 'export MYSQL_PWD="$MYSQL_ROOT_PASSWORD"; exec mysql -uroot --default-character-set=utf8mb4 news_event' < backups/news_event_YYYYMMDD_HHMMSS.sql
sudo docker compose -f deploy/docker-compose.yml start backend frontend
```

恢复后按“第四节”重新核对表数量、新闻状态和接口。

### 3. 更新已上线版本

每次更新都按以下顺序执行：

1. 先按上一节完整备份数据库，并确认备份文件非空。
2. 切换到已验收的提交：`git pull --ff-only`，或按发布说明检出指定标签/提交。
3. 如果版本说明包含表结构变更，先在现有数据库执行该版本明确要求的 upgrade 脚本；不要在新库上补跑历史脚本。示例：

   ```bash
   sudo docker compose -f deploy/docker-compose.yml exec -T mysql sh -c 'export MYSQL_PWD="$MYSQL_ROOT_PASSWORD"; exec mysql -uroot --default-character-set=utf8mb4 news_event' < sql/upgrade-版本文件名.sql
   ```

4. 重建并替换容器：

   ```bash
   sudo docker compose -f deploy/docker-compose.yml up -d --build
   sudo docker compose -f deploy/docker-compose.yml ps
   ```

5. 按第四节做快速验收，至少覆盖首页、82 条新闻、SQL 状态分布、五类角色登录、AI 问答、SPA 子路由和 `/api/hello`。

只重建应用镜像不会重新执行 MySQL 初始化脚本，也不会删除 `mysql_data`、`backend_uploads`、`backend_backups` 数据卷。

## 六、可选：域名与 HTTPS

把域名 A 记录解析到服务器公网 IP，在安全组放行 443；可使用云平台免费证书，或在宿主机反向代理或 Certbot 方案中终止 TLS，再把流量转发到前端容器的 80 端口。启用 HTTPS 后配置 80 到 443 的跳转，并重新验证 SPA 子路由、`/api/hello` 和 AI SSE 流式回答。没有域名时直接用 `http://服务器IP` 演示即可。

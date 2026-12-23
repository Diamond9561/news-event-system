# 国际新闻事件管理系统

基于 Spring Boot 3 + MyBatis-Plus + MySQL + Vue 3 + Element Plus 的国际新闻事件管理系统，包含前台浏览端和后台管理端。

- 前台：访客浏览新闻与事件、搜索、注册登录、注册用户收藏事件。
- 后台：新闻编辑、事件管理、审核发布、用户管理、信源管理、标签管理、操作日志、研判统计。
- 认证与权限：MD5 密码摘要 + JWT + HandlerInterceptor，不使用 Spring Security、Redis 等手册外技术。

## 环境要求

- JDK 17
- Maven 3.9+（项目内置 Maven Wrapper）
- MySQL 8.0
- Node.js 22.18+ 或 24.12+（见当前 `frontend/package.json` 的 `engines`）
- Docker Desktop（可选，用于容器化部署）

> 手册原技术基线写的是 Node 18.18.2，但当前前端依赖为 Vite 8、Vue Router 5、Pinia 4，需要 Node 22.18+ 或 24.12+。降级到 Node 18 需要同时降级 Vite、Vue Router、Pinia 等依赖，存在构建风险；本次未擅自降级，详见文末“前端依赖版本说明”。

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
│  ├─ schema.sql                    # 建库建表（含 operation_log）
│  └─ seed.sql                      # 可重复执行的初始化数据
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
├─ 国际新闻事件管理系统-项目完成情况汇总.docx
└─ README.md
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

`seed.sql` 使用固定主键和 `ON DUPLICATE KEY UPDATE id = id`，重复执行不会新增重复数据，也不会覆盖已存在的行。默认数据库名：`news_event`。

### 2. 启动后端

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

### 3. 启动前端

```powershell
cd frontend
npm install
npm run dev
```

- 地址：`http://localhost:5173`
- Vite 将 `/api` 代理到 `http://localhost:8081`
- 生产构建：`npm run build`

### 4. Docker 启动（可选）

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

## 测试账号

| 账号 | 角色 | 默认密码 | 主要用途 |
|---|---|---|---|
| `admin` | 系统管理员 | `123456` | 用户、信源、标签、操作日志 |
| `editor` | 新闻编辑 | `123456` | 新闻、事件管理，提交审核 |
| `reviewer` | 审核编辑 | `123456` | 审核中心：通过、驳回、下线 |
| `analyst` | 研判分析员 | `123456` | 研判统计 |
| `user` | 普通用户 | `123456` | 前台浏览、收藏事件 |

密码使用 MD5 摘要存储，仅用于课程演示，正式上线前应升级为加盐哈希或 BCrypt。

## 角色权限

- `USER`：无后台菜单，只能使用前台浏览和收藏。
- `EDITOR`：只能进入新闻管理、事件管理；不能访问审核、用户、信源、标签、日志页面。
- `REVIEWER`：只能进入审核台；不能修改新闻正文。
- `ADMIN`：只能管理用户、信源、标签、操作日志；不能进入新闻编辑页或审核台，不能直接发稿。
- `ANALYST`：只能查看研判统计，不能编辑或发布。

后端拦截器同时做角色校验，前端菜单和路由守卫不是唯一权限控制。

## 接口测试

测试集合位于 [tests/news-event-system.postman_collection.json](tests/news-event-system.postman_collection.json)，包含主流程 12 条用例、测试数据准备和 404 补充检查。

```powershell
npx --yes newman run tests/news-event-system.postman_collection.json
```

运行前请确认后端已启动、数据库已初始化。测试会创建两条标题以 `AUTO_TEST_NEWS_` 开头的测试新闻，测试后可按 [tests/README.md](tests/README.md) 的说明清理。

## 操作日志与研判统计

- 操作日志表：`operation_log`，记录登录、提交审核、审核通过、驳回、发布、下线等关键动作，字段包括操作人、动作、对象和时间。
- 管理员日志接口：`GET /api/logs`（仅 ADMIN）。
- 研判统计接口：`GET /api/analytics`（仅 ANALYST），包含新闻总数、事件总数、待审数量、按地区统计、按事件类型统计、最近 7 天发布趋势。

## 前端依赖版本说明

当前 `frontend/package.json` 使用：

- Node 22.18+ / 24.12+
- Vite 8.x
- Vue Router 5.x
- Pinia 4.x

手册基线为 Node 18.18.2、Vite（随 Vue 3）、Vue Router 4.x、Pinia 2.x。若验收环境必须使用 Node 18，需要评估并降级 Vite、Vue Router、Pinia 等依赖，当前项目未做降级，以免破坏已验证通过的构建和页面。

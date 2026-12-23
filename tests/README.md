# 接口测试集说明

本目录包含主流程接口测试集合：

- `news-event-system.postman_collection.json`：Postman / Apifox 可导入的 Collection v2.1 文件。
- `cleanup-auto-test.sql`：清理自动化测试创建的测试新闻及关联审核记录、日志。

## 运行前提

1. MySQL 已执行 `sql/schema.sql`，且已导入 `sql/seed.sql`。
2. 后端在 `http://localhost:8081` 启动。
3. 5 个测试账号仍使用初始密码 `123456`。
4. 数据库包含 `operation_log` 表（`schema.sql` 中已更新）。
5. 如需验证内容字段，数据库应已包含 `event.description`、`event.latest_progress`、`news.key_points`（全新 schema 或已执行升级脚本）。

## 运行方式

### 方式一：Postman / Apifox

导入 `news-event-system.postman_collection.json` 后，按 Collection 顺序运行即可。

Collection 变量默认：

```text
baseUrl = http://localhost:8081/api
```

### 方式二：Newman 命令行

```powershell
npx --yes newman run tests/news-event-system.postman_collection.json
```

## 用例划分

Collection 按顺序包含：

- `00 准备测试数据（不计入用例数）`：登录并准备编辑、审核、用户、研判分析员、管理员令牌，创建两条测试草稿。
- `01 登录成功/失败`
- `02 未登录返回 401`
- `03 无权限返回 403`
- `04 必填校验返回 400`
- `05 重复 source_url 返回 409`
- `06 提交审核`
- `07 审核通过`
- `08 审核驳回`
- `09 新闻下线`
- `10 收藏事件`
- `11 分页查询`
- `12 研判统计`
- `13 新增功能验收（首页/筛选/详情/个人中心/权限）`：15 个请求，覆盖：
  - 首页概览公开访问；
  - 新闻标签、信源、发布时间、排序、组合筛选；
  - 事件关注级别、类型、组合筛选；
  - 事件详情内容字段和统计字段；
  - 个人中心与收藏最新动态；
  - 个人中心未登录 401；
  - 编辑、管理员访问研判统计 403；
  - 新闻详情要点摘录。
- `补充检查`：资源不存在返回 404。

原有主流程 12 条用例仍保留，加上测试数据准备、13 组新增验收请求和 404 补充检查，当前共 **37 个请求、37 组断言**；Newman 全部通过。

其中登录用例包含成功、失败两个请求，提交审核用例包含草稿 A、草稿 B 两个请求；新增日期筛选请求使用 Pre-request Script 动态生成最近 7 天日期，不依赖固定日期。

## 预期状态码

| 场景 | HTTP 状态码 |
|---|---|
| 登录成功 | 200 |
| 登录失败 | 400 |
| 参数校验失败 | 400 |
| 未登录 | 401 |
| 无权限 | 403 |
| 资源不存在 | 404 |
| 重复 source_url / 状态冲突 | 409 |
| 正常业务请求 | 200 |

## 测试数据与清理

测试会创建两条标题以 `AUTO_TEST_NEWS_` 开头、`source_url` 以 `https://auto-test.local/` 开头的新闻，用于提交、审核通过、驳回和下线流程。新增验收用例均为只读请求，不创建业务数据。

测试结束后可执行：

```powershell
mysql -uroot -p123456 < tests/cleanup-auto-test.sql
```

清理脚本只删除匹配上述测试 `source_url` 前缀的新闻，以及这些新闻关联的 `news_tag`、`review_record` 和对应 `operation_log` 记录。登录日志不会被该脚本清理。

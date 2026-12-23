# 接口测试集说明

本目录包含主流程接口测试集合：

- `news-event-system.postman_collection.json`：Postman / Apifox 可导入的 Collection v2.1 文件。
- `cleanup-auto-test.sql`：清理自动化测试创建的测试新闻及关联审核记录、日志。

## 运行前提

1. MySQL 已执行 `sql/schema.sql`，且已导入 `sql/seed.sql`。
2. 后端在 `http://localhost:8081` 启动。
3. 5 个测试账号仍使用初始密码 `123456`。
4. 数据库包含 `operation_log` 表（`schema.sql` 中已更新）。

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

- `00 准备测试数据（不计入 12 条用例）`：登录并准备编辑、审核、用户、研判分析员令牌，创建两条测试草稿。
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
- `补充检查`：资源不存在返回 404。

其中登录用例包含成功、失败两个请求，提交审核用例包含草稿 A、草稿 B 两个请求；主流程 12 条用例共 21 个请求与 21 组断言。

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

测试会创建两条标题以 `AUTO_TEST_NEWS_` 开头、`source_url` 以 `https://auto-test.example.com/` 开头的新闻，用于提交、审核通过、驳回和下线流程。

测试结束后可执行：

```powershell
mysql -uroot -p123456 < tests/cleanup-auto-test.sql
```

清理脚本只删除匹配上述测试 `source_url` 前缀的新闻，以及这些新闻关联的 `news_tag`、`review_record` 和对应 `operation_log` 记录。登录日志不会被该脚本清理。

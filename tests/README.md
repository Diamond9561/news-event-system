# 接口测试集说明

本目录包含接口测试集合与自动化清理脚本：

- `news-event-system.postman_collection.json`：Postman / Apifox 可导入的 Collection v2.1 文件。
- `fixtures/news-import.csv`：批量导入测试用的 CSV 文件（含有效行、数据库重复、文件内重复、缺字段、无效分类）。
- `cleanup-auto-test.sql`：清理自动化测试创建的测试新闻、临时分类及关联审核记录、日志。

## 运行前提

1. MySQL 已执行 `sql/schema.sql`，且已导入 `sql/seed.sql`。
2. 后端在 `http://localhost:8081` 启动。
3. 5 个测试账号仍使用初始密码 `123456`。
4. 数据库包含 `news_category` 表、内容字段与图片字段（全新 schema，或已执行升级脚本）。
5. 如使用文件上传用例，请在仓库根目录执行命令（相对路径为 `tests/fixtures/news-import.csv`）。

## 运行方式

### 方式一：Postman / Apifox

导入 `news-event-system.postman_collection.json` 后，按 Collection 顺序运行即可。批量导入用例需要工作目录可访问 `tests/fixtures/news-import.csv`。

Collection 变量默认：

```text
baseUrl = http://localhost:8081/api
```

### 方式二：Newman 命令行

```powershell
npx --yes newman run tests/news-event-system.postman_collection.json
```

运行结束后执行清理：

```powershell
mysql -uroot -p123456 --default-character-set=utf8mb4 < tests/cleanup-auto-test.sql
```

## 用例划分

Collection 按顺序包含：

- `00 准备测试数据（不计入用例数）`：登录编辑、审核、用户、研判分析员、管理员令牌，创建两条带分类、内容与图片字段的测试草稿。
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
- `13 新增功能验收（首页/筛选/详情/个人中心/权限）`：15 个请求，覆盖首页概览与轮播数据、新闻筛选、事件筛选、事件详情统计、个人中心与推荐新闻、未登录 401、研判统计 403、组合筛选和新闻详情要点/图片/相关内容。
- `14 规范新增接口（分类/采编/审核）`：20 个请求，覆盖：
  - 分类列表公开访问、新闻分类筛选；
  - 新闻创建缺少分类 400；
  - 编辑创建分类 403，管理员新增/编辑/删除分类；
  - 采编稿件统计、编辑下载 CSV 模板；
  - 批量导入预览（含重复与缺字段行）、导入提交、导入默认草稿状态；
  - 管理员访问采编/审核/导入接口 403；
  - 审核工作台统计、我的审核记录；
  - 编辑访问用户管理 403、研判分析员修改新闻 403。
- `15 分类主题页与角色个人中心`：28 个请求，覆盖：
  - 新闻资讯、时政、国际分类主题页数据，以及不存在分类 404；
  - 新闻资讯聚合检索；
  - 用户关注/取消关注分类、关注状态落库；
  - 研判分析员特别关注切换、特别关注排序、取消关注；
  - 用户观看历史、编辑我的稿件/导入记录/采编统计；
  - 审核待办复核、审核统计趋势；
  - 管理员管理概览、我的操作记录、研判分析员个人统计；
  - 审核消息通知、标记已读、跨用户操作被拒绝；
  - 旧密码错误 400、角色越权 403、未登录 401。
- `补充检查`：资源不存在返回 404。

当前集合共 **85 个请求、85 组测试脚本/断言**，Newman 全部通过。原有主流程 12 条用例仍保留并全部通过。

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

测试会创建：

- 两条标题以 `AUTO_TEST_NEWS_` 开头、`source_url` 以 `https://auto-test.local/` 开头的新闻；
- 一次批量导入生成的 `AUTO_TEST_IMPORT_VALID` 草稿（`source_url` 为 `https://auto-test.local/import-valid`）；
- 一个分类编码以 `auto_test_cat_` 开头的临时分类（测试结束时删除；异常中断时由清理脚本兜底）。

清理脚本只删除匹配 `https://auto-test.local/` 前缀的测试新闻及其关联的 `news_tag`、`review_record`、对应 `operation_log`、`user_notification`，并删除自动化测试导入产生的 `news_import_record` 与未被引用的 `auto_test_cat_%` 临时分类；不会清理种子数据或其他业务数据。登录日志不会被该脚本清理。

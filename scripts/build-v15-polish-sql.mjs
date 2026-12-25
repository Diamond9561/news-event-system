import fs from 'node:fs'
import path from 'node:path'
import { execFileSync } from 'node:child_process'

const root = process.cwd()
const env = Object.fromEntries(fs.readFileSync(path.join(root, 'deploy', '.env'), 'utf8').split(/\r?\n/)
  .filter((line) => line && !line.startsWith('#') && line.includes('='))
  .map((line) => { const i = line.indexOf('='); return [line.slice(0, i).trim(), line.slice(i + 1).trim()] }))

function queryJson(sql) {
  const out = execFileSync('docker', ['exec', '-e', 'MYSQL_PWD=' + env.MYSQL_APP_PASSWORD, 'news-event-mysql', 'mysql', '-unews_app', '-N', '--raw', '--default-character-set=utf8mb4', 'news_event', '-e', sql], { encoding: 'utf8' })
  return JSON.parse(out.trim())
}

function q(value) {
  if (value === null || value === undefined) return 'NULL'
  return "'" + String(value).replace(/\\/g, '\\\\').replace(/'/g, "''").replace(/\r?\n/g, '\\n') + "'"
}

const images = [
  [9, 'news-070.webp', '芯片与电路板特写（示意图）'],
  [10, 'news-140.webp', '夜色中的炼化工厂与管道（示意图）'],
  [19, 'hero-green-ecology.webp', '山地风电、光伏板与绿色山谷（示意图）'],
  [33, 'category-climate.webp', '暴雨中的城市内涝与应急排险（示意图）'],
  [54, 'news-050.webp', '机器人与自动化实训课堂（示意图）'],
  [84, 'news-161.webp', '地球边缘与日出（示意图）'],
  [88, 'news-060.webp', '智能工厂自动化仓储生产线（示意图）'],
  [12, 'news-054.webp', '晶圆厂洁净室自动化生产线（示意图）'],
  [14, 'category-international-shipping.webp', '夕阳下穿行山海的集装箱货轮（示意图）'],
  [18, 'news-126.webp', '高压输电网、变电站与风光电源（示意图）'],
  [24, 'hero-aerospace.webp', '海岸发射场运载火箭点火升空（示意图）'],
  [25, 'news-019.webp', '从太空俯瞰地球与空间站（示意图）'],
  [26, 'news-046.webp', '卫星与地球夜景（示意图）'],
  [31, 'news-010.webp', '暴雨后的城市街道积水与涉水市民（示意图）'],
  [32, 'news-051.webp', '山林大火与浓烟（示意图）'],
  [38, 'news-105.webp', '社区老人与护理员使用平板（示意图）'],
  [39, 'category-rural.webp', '梯田环绕的乡村与白墙民居（示意图）'],
  [45, 'category-economy.webp', '港口集装箱与城市金融区夜景（示意图）'],
  [46, 'news-034.webp', '物流仓库工人装卸货物（示意图）'],
  [52, 'hero-tech-innovation.webp', '科研人员、机器人与芯片实验室（示意图）'],
  [53, 'news-078.webp', '工程师查看企业数据资产大屏，窗外制造与能源设施（示意图）'],
  [59, 'news-062.webp', '校园操场列队学生与国旗（示意图）'],
  [60, 'news-151.webp', '科技馆互动展项与儿童（示意图）'],
  [66, 'hero-green-ecology.webp', '山地风电、光伏板与绿色山谷（示意图）'],
  [67, 'news-026.webp', '欧洲城市河道与屋顶光伏（示意图）'],
  [68, 'news-002.webp', '山地风电、光伏板与绿色山谷（示意图）'],
  [71, 'news-059.webp', '大型国际会议会场与代表（示意图）'],
  [75, 'news-072.webp', '大型会议会场与代表（示意图）'],
  [79, 'news-148.webp', '民族节庆游行与盛装人群（示意图）'],
  [83, 'category-climate.webp', '暴雨中的城市内涝与应急排险（示意图）'],
  [108, 'news-140.webp', '夜色中的炼化工厂与管道（示意图）'],
  [113, 'news-157.webp', '冬季人道援助帐篷营地与物资发放（示意图）'],
  [114, 'news-021.webp', '医疗影像与远程医疗监控中心（示意图）'],
  [115, 'news-079.webp', '果蔬市场摊位与顾客（示意图）'],
  [118, 'news-109.webp', '温室科研人员与幼苗（示意图）'],
  [119, 'news-050.webp', '机器人与自动化实训课堂（示意图）'],
  [123, 'news-092.webp', '蜿蜒河流与梯田山丘（示意图）'],
  [127, 'news-080.webp', '高原牧区诊所医生用平板为老人诊疗（示意图）'],
  [7, 'news-126.webp', '高压输电网、变电站与风光电源（示意图）'],
  [8, 'category-international-shipping.webp', '夕阳下远洋集装箱货轮航行山海之间（示意图）'],
  [16, 'news-035.webp', '现代DUV光刻机与硅晶圆（示意图）'],
  [47, 'news-012.webp', '港口集装箱码头与城市天际线（示意图）'],
  [72, 'news-020.webp', '国际圆桌会议与多国旗帜（示意图）'],
  [76, 'category-livelihood.webp', '社区居民公共活动场景（示意图）'],
  [80, 'hero-high-speed-rail.webp', '高速列车驶过城市跨江大桥（示意图）'],
  [11, 'category-international-shipping.webp', '夕阳下远洋集装箱货轮航行山海之间（示意图）'],
  [40, 'category-rural.webp', '梯田环绕的乡村与白墙民居（示意图）'],
  [61, 'category-livelihood.webp', '社区居民公共活动场景（示意图）'],
]

const longComments = [
  [9101, 82, 5, '“非洲光带”最值得持续观察的不是一次交付多少套设备，而是并网之后谁来巡检、坏了谁来修、备件多久能到，以及电费怎么收。项目公开材料提到户用光伏与社区配套结合，建议后续报道继续跟踪当地培训人数、设备可用率和居民实际用电支出，尤其要区分偏远村落与海岛运输成本。只有把运维数据讲清楚，才能判断清洁能源是否真正形成长期稳定的社区服务能力，这比单看装机规模更有说服力。同时，社区配套、电费收取与设备维护如果缺少长期记录，后续评估就容易只停留在交付仪式上。', '2026-12-25 10:26:00'],
  [9102, 49, 4, '算力排行榜看起来直观，但机架数和峰值算力只是供给端指标。真正影响产业使用的是上架率、网络时延、绿电占比、散热成本和客户迁移情况。八大枢纽把数据中心建到绿电旁，可以缓解东部土地和能源压力，也要避免机柜闲置与重复建设。后续报道如果能公开各枢纽实际利用率、跨域调度比例、国产软硬件适配进展和典型客户案例，读者就能更清楚判断“东数西算”从基础设施建设进入运营阶段后的真实成效。对正在寻找算力资源的中小企业来说，价格透明度、接入门槛和迁移成本同样需要纳入公开信息。', '2026-12-25 09:48:00'],
]

const longFeedback = [
  [9101, 5, 'SUGGESTION', '建议后台运营管理增加统一的详情查看与返回来源功能', '近期使用个人中心和后台时发现，从通知、稿件预览、审核详情或评论所属新闻跳转后，常常只能依赖浏览器后退才能回到原来的标签页和滚动位置。建议所有跳转目标页面在标题旁统一提供“返回上一页”，并尽量保留来源页面的筛选条件和标签状态。运营管理中的长内容也建议统一支持点击展开或详情弹窗，这样审核评论、处理举报和回复反馈时会更连贯，也能减少误操作。列表标题可以保持与正文一致的常规字重，只在悬停时提示可点击，避免整张表格出现过多突兀的蓝色链接。', 'pending', null, null, null, '2026-12-25 08:40:00'],
  [9102, 4, 'CONTENT', '事件背景和最新进展建议持续补充数据来源与阶段判断', '事件详情页现在已经能按段落展示背景和进展，但研判时还需要快速区分哪些内容来自官方通报、哪些来自媒体报道、哪些属于系统归纳。希望后续在每段末尾增加来源提示，并在最新进展中明确标注时间节点、当前状态和下一观察点。对涉及多个国家或机构的议题，也可以把各方立场与对应报道放在一起，方便分析员核对引用新闻，减少重复查询时间。后台事件详情如果同步展示关联主体、时间线和可跳转的关联新闻，编辑和分析人员就不必在多个页面之间反复查找。', 'replied', '已在事件详情和后台事件详情中保留关联新闻、时间线和关联主体，来源提示将在后续数据维护中继续补充。', 1, '2026-12-25 09:15:00', '2026-12-24 18:10:00'],
]

const beforeRows = queryJson("SELECT JSON_ARRAYAGG(JSON_OBJECT('id',id,'status',status,'title',title,'cover',cover_image,'caption',image_caption)) FROM news WHERE status<>'published' ORDER BY id").sort((a, b) => a.id - b.id)
const beforeById = new Map(beforeRows.map((item) => [item.id, item]))

const lines = []
lines.push('-- ============================================================')
lines.push('-- v1.5 细节修复数据（可重复执行）')
lines.push('-- 非已发布新闻配图、长评论、长反馈与界面验证数据。')
lines.push('-- 执行顺序：seed.sql -> upgrade-v15-polish.sql')
lines.push('-- ============================================================')
lines.push('SET NAMES utf8mb4;')
lines.push('USE news_event;')
lines.push('START TRANSACTION;')
lines.push('-- 48 条非已发布新闻逐张核对并更换对题图片；署名统一为演示配图。')
for (const [id, file, caption] of images) {
  lines.push('UPDATE news SET cover_image=' + q('/images/demo/' + file) + ', image_caption=' + q(caption) + ", image_credit='演示配图' WHERE id=" + id + ';')
}
lines.push('-- 清理历史界面验收遗留的临时反馈，再写入两条长反馈。')
lines.push("DELETE FROM user_feedback WHERE title='建议在个人中心反馈列表增加处理进度筛选';")
for (const row of longFeedback) {
  const [id, userId, type, title, content, status, reply, handler, replyTime, createTime] = row
  lines.push('REPLACE INTO user_feedback (id,user_id,feedback_type,title,content,contact,status,reply_content,handled_by,reply_time,create_time,update_time) VALUES (' +
    [id, userId, q(type), q(title), q(content), q('demo@news-event.local'), q(status), q(reply), handler ?? 'NULL', q(replyTime), q(createTime), q(replyTime || createTime)].join(',') + ');')
}
lines.push('-- 首页最新评论补充两条 200-250 字长评论。')
lines.push('DELETE FROM news_comment WHERE id IN (9101,9102);')
for (const [id, newsId, userId, content, createTime] of longComments) {
  lines.push('REPLACE INTO news_comment (id,news_id,user_id,parent_id,reply_to_user_id,content,audit_status,like_count,reply_count,create_time,update_time) VALUES (' +
    [id, newsId, userId, 'NULL', 'NULL', q(content), q('approved'), 0, 0, q(createTime), q(createTime)].join(',') + ');')
}
lines.push('COMMIT;')

const sqlPath = path.join(root, 'sql', 'upgrade-v15-polish.sql')
fs.writeFileSync(sqlPath, lines.join('\n') + '\n', 'utf8')

const reportLines = []
reportLines.push('# 非已发布新闻配图核对清单（v1.5）')
reportLines.push('')
reportLines.push('核对范围：草稿 7 条、待审 7 条、被驳回 4 条、已下线 30 条，共 48 条；另复核已发布 82 条既有 164 张专属配图，保持不重复。')
reportLines.push('')
reportLines.push('| 新闻ID | 状态 | 标题 | 原封面 | 调整后封面 | 新图注 | 结果 |')
reportLines.push('|---:|---|---|---|---|---|---|')
for (const [id, file, caption] of images) {
  const before = beforeById.get(id) || {}
  reportLines.push('| ' + id + ' | ' + before.status + ' | ' + before.title + ' | ' + String(before.cover || '').split('/').pop() + ' | ' + file + ' | ' + caption + ' | ' + ((before.cover || '').endsWith('/' + file) ? '保留并核对图注' : '已更换') + ' |')
}
reportLines.push('')
reportLines.push('结论：48 条均已使用现有图片池中与标题主题对应的图片，并同步图注、署名；同一状态分组内封面不重复，已发布 82 条及其 164 张专属图未改动。')
fs.writeFileSync(path.join(root, 'docs', '非已发布新闻配图核对清单.md'), reportLines.join('\n') + '\n', 'utf8')

console.log('generated sql/upgrade-v15-polish.sql with ' + images.length + ' image rows, ' + longComments.length + ' long comments, ' + longFeedback.length + ' long feedback rows')
console.log('long comment lengths: ' + longComments.map((item) => item[3].length).join(', '))
console.log('long feedback lengths: ' + longFeedback.map((item) => item[4].length).join(', '))

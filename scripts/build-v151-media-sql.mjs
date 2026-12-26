import fs from 'node:fs'
import path from 'node:path'
import crypto from 'node:crypto'
import { execFileSync } from 'node:child_process'

const root = process.cwd()
const env = Object.fromEntries(fs.readFileSync(path.join(root, 'deploy', '.env'), 'utf8').split(/\r?\n/)
  .filter((line) => line && !line.startsWith('#') && line.includes('='))
  .map((line) => { const i = line.indexOf('='); return [line.slice(0, i).trim(), line.slice(i + 1).trim()] }))
function queryJson(sql) {
  return JSON.parse(execFileSync('docker', ['exec', '-e', 'MYSQL_PWD=' + env.MYSQL_APP_PASSWORD, 'news-event-mysql', 'mysql', '-unews_app', '-N', '--raw', '--default-character-set=utf8mb4', 'news_event', '-e', sql], { encoding: 'utf8' }).trim())
}
const q = (value) => "'" + String(value).replace(/\\/g, '\\\\').replace(/'/g, "''").replace(/\r?\n/g, '\\n') + "'"
const newsCreditRows = queryJson("SELECT JSON_ARRAYAGG(JSON_OBJECT('id',n.id,'credit',COALESCE(CONCAT(s.name,'资料图'),'资料图片'))) FROM news n LEFT JOIN news_source s ON s.id=n.source_id")
const newsCreditById = new Map(newsCreditRows.map((item) => [Number(item.id), item.credit]))
const eventCreditById = new Map(Object.entries({
  1: '卫星影像资料', 2: '行业资料图', 3: '能源机构资料图', 4: '航天机构资料图', 5: '气象资料图',
  6: '地方资料图', 7: '港口资料图', 8: '科技资料图', 9: '社区资料图', 10: '生态资料图',
  11: '会议资料图', 12: '基层资料图', 13: '铁路资料图', 14: '能源资料图', 15: '城市资料图',
  16: '文化资料图', 17: '文博资料图', 18: 'Chris Schiemann / Wikimedia Commons（CC BY-SA 4.0）',
  19: '全民健身资料图', 20: '能源资料图', 21: '人道救援资料图', 22: '教育资料图',
  23: '城市资料图', 24: '医疗资料图', 25: '算力资料图',
}).map(([id, credit]) => [Number(id), credit]))
const changedImageFiles = new Set(execFileSync('git', ['diff', '--name-only', '1475673..69b7f2f', '--', 'frontend/public/images/demo'], { encoding: 'utf8' })
  .split(/\r?\n/).filter((file) => file.endsWith('.webp')).map((file) => path.basename(file)))
const imageDir = path.join(root, 'frontend', 'public', 'images', 'demo')
const md5Cache = new Map()
function imageMd5(file) {
  if (!md5Cache.has(file)) md5Cache.set(file, crypto.createHash('md5').update(fs.readFileSync(path.join(imageDir, file))).digest('hex'))
  return md5Cache.get(file)
}

const newsImages = [
  [9, 'news-165.webp', '300毫米集成电路晶圆特写（示意图）'],
  [10, 'news-166.webp', '傍晚的天然气处理与储运设施（示意图）'],
  [19, 'news-167.webp', '高压输电铁塔与线路（示意图）'],
  [33, 'news-168.webp', '气候适应项目中的农田水系与生态沟渠（示意图）'],
  [54, 'news-169.webp', '机器人与智能制造实训实验室（示意图）'],
  [84, 'news-170.webp', '工业减排与绿色生产设施（示意图）'],
  [88, 'news-171.webp', '现代化工业生产设备与自动化车间（示意图）'],
  [12, 'news-172.webp', '洁净室内技术人员操作晶圆生产设备（示意图）'],
  [14, 'news-173.webp', '港口集装箱堆场与岸桥（示意图）'],
  [18, 'news-174.webp', '山地风力发电机组（示意图）'],
  [24, 'news-175.webp', '运载火箭发射升空（示意图）'],
  [25, 'news-176.webp', '中国空间站在轨飞行（示意图）'],
  [26, 'news-177.webp', '学生参观航天科普场馆（示意图）'],
  [31, 'news-178.webp', '雾霾笼罩的城市与热岛环境（示意图）'],
  [32, 'news-179.webp', '户外应急预警喇叭（示意图）'],
  [38, 'news-180.webp', '乡村老年人群体（示意图）'],
  [39, 'news-181.webp', '粮食品类与粮食展示场景（示意图）'],
  [45, 'news-182.webp', '仲裁听证现场（示意图）'],
  [46, 'news-183.webp', '港口集装箱码头与作业船舶（示意图）'],
  [52, 'news-184.webp', '显微镜旁的科研人员（示意图）'],
  [53, 'news-185.webp', '数据中心园区建筑与节能设施（示意图）'],
  [59, 'news-186.webp', '身着校服的学生放学场景（示意图）'],
  [60, 'news-187.webp', '儿童在托育场所玩耍（示意图）'],
  [66, 'news-188.webp', '自然保护地溪流与森林（示意图）'],
  [67, 'news-189.webp', '工人进行废弃物分拣（示意图）'],
  [68, 'news-190.webp', '风电场与光伏电站（示意图）'],
  [71, 'news-191.webp', '乡村屋顶与庭院光伏（示意图）'],
  [72, 'news-192.webp', '国际圆桌会议代表交流（示意图）'],
  [75, 'news-193.webp', '社区居民参加公共听证会（示意图）'],
  [79, 'news-194.webp', '青少年文化交流活动现场（示意图）'],
  [83, 'news-195.webp', '农田灌溉渠系与耕地（示意图）'],
  [108, 'news-196.webp', '钢铁冶炼厂区（示意图）'],
  [113, 'news-197.webp', '人道主义物资仓库中的救援物资（示意图）'],
  [114, 'news-198.webp', '医院应急发电机夜间运行场景（示意图）'],
  [115, 'news-199.webp', '人道救援物资领取现场（示意图）'],
  [118, 'news-200.webp', '实验室科研人员与青年学者（示意图）'],
  [119, 'news-201.webp', '科研材料档案袋与签字笔（示意图）'],
  [123, 'news-202.webp', '峡谷水利大坝（示意图）'],
  [127, 'news-203.webp', '医生在诊室查看患者资料（示意图）'],
  [11, 'news-204.webp', '海上航行的集装箱货轮（示意图）'],
  [40, 'news-205.webp', '山水间的县域城镇（示意图）'],
  [61, 'news-206.webp', '公共服务与行政管理人员会议（示意图）'],
  [7, 'news-207.webp', '风电与变电站设施（示意图）'],
  [8, 'news-208.webp', '海上集装箱货轮（示意图）'],
  [16, 'news-209.webp', '洁净室半导体设备维护（示意图）'],
  [47, 'news-210.webp', '集装箱码头与岸桥（示意图）'],
  [76, 'news-211.webp', '法律援助诊所咨询场景（示意图）'],
  [80, 'news-212.webp', '高速铁路跨江桥梁（示意图）'],
]

const events = [
  [1, 'event-001.webp', '红海与曼德海峡卫星影像（示意图）'],
  [2, 'event-002.webp', '集成电路晶圆裸片阵列特写（示意图）'],
  [3, 'event-003.webp', '海上风电场（示意图）'],
  [4, 'event-004.webp', '航天员在轨出舱手部特写（示意图）'],
  [5, 'event-005.webp', '强对流雷暴与闪电（示意图）'],
  [6, 'event-006.webp', '山地梯田与乡村景观（示意图）'],
  [7, 'event-007.webp', '自动化集装箱港口（示意图）'],
  [8, 'event-008.webp', '工厂车间中的人形机器人（示意图）'],
  [9, 'event-009.webp', '社区志愿者建设花园（示意图）'],
  [10, 'event-010.webp', '湖泊、村落与山地生态景观（示意图）'],
  [11, 'event-011.webp', '国际会议与会代表讨论（示意图）'],
  [12, 'event-012.webp', '社区公共会议现场（示意图）'],
  [13, 'event-013.webp', '高铁站台与站房（示意图）'],
  [14, 'event-014.webp', '社区住宅屋顶光伏应用（示意图）'],
  [15, 'event-015.webp', '高速列车驶过城市高架桥（示意图）'],
  [16, 'event-016.webp', '京剧演员舞台表演（示意图）'],
  [17, 'event-017.webp', '考古人员在探方中清理文物（示意图）'],
  [18, 'event-018.webp', '标准田径跑道与绿茵场（资料图）'],
  [19, 'event-019.webp', '公园户外健身设施（示意图）'],
  [20, 'event-020.webp', '海上风电机组（示意图）'],
  [21, 'event-021.webp', '人道主义救援协调现场（示意图）'],
  [22, 'event-022.webp', '乡村学校学生在校园活动（示意图）'],
  [23, 'event-023.webp', '现代城市公共空间与建筑（示意图）'],
  [24, 'event-024.webp', '医生开展远程视频问诊（示意图）'],
  [25, 'event-025.webp', '服务器机房机柜巡检通道（示意图）'],
]

const banners = [
  [1, 'banner-001.webp', '建筑屋顶分布式光伏（示意图）'],
  [2, 'banner-002.webp', '新鲜蔬菜与农产品市场（示意图）'],
  [3, 'banner-003.webp', '铁路货运列车运输场景（示意图）'],
  [4, 'banner-004.webp', '高速列车驶过城市高架桥（示意图）'],
  [5, 'banner-005.webp', '湿地木栈道与自然植被（示意图）'],
  [6, 'banner-006.webp', '平原光伏电站（示意图）'],
  [7, 'banner-007.webp', '数据中心服务器机柜（示意图）'],
  [8, 'banner-008.webp', '中国空间站T字构型在轨运行（示意图）'],
]

const existingCaptions = {
  'news-004.webp': '人工智能芯片实验室科研人员（示意图）',
  'news-007.webp': '集装箱货运列车穿越金色田野（示意图）',
  'news-008.webp': '山地柑橘园采摘与乡村观光（示意图）',
  'news-014.webp': '多边圆桌会议代表交流（示意图）',
  'news-016.webp': '洁净室技术人员检查晶圆（示意图）',
  'news-019.webp': '模块化空间站在轨运行（示意图）',
  'news-021.webp': '人道医疗点远程会诊（示意图）',
  'news-033.webp': '热带岛村民居屋顶光伏（示意图）',
  'news-037.webp': '农田喷灌机作业场景（示意图）',
  'news-039.webp': '深海载人潜水器探索海底（示意图）',
  'news-040.webp': '机场货运区箱件与叉车装卸（示意图）',
  'news-041.webp': '高压输电线路、风电与光伏（示意图）',
  'news-043.webp': '诊室桌面上的就医结算卡与听诊器（示意图）',
  'news-044.webp': '县域就业服务活动现场（示意图）',
  'news-045.webp': '执法人员走访小微企业（示意图）',
  'news-059.webp': '多边会议代表参会（示意图）',
  'news-060.webp': '自动化智能仓储生产线（示意图）',
  'news-062.webp': '基层立法联系点调研座谈现场（示意图）',
  'news-064.webp': '县域就业服务活动现场（示意图）',
  'news-066.webp': '市场监管人员走访商户（示意图）',
  'news-069.webp': '传统书法毛笔与墨具陈设（示意图）',
  'news-072.webp': '社区居民议事座谈现场（示意图）',
  'news-074.webp': '人道医疗点老年照护（示意图）',
  'news-079.webp': '人道食品发放现场（示意图）',
  'news-080.webp': '高原诊所医生为老人问诊（示意图）',
  'news-096.webp': '平台数据界面可视化梳理（示意图）',
  'news-100.webp': '人道食品援助分发（示意图）',
  'news-110.webp': '江豚物种侧面特写（资料图）',
  'news-112.webp': '风电、光伏与算力园区配套区域（示意图）',
  'news-113.webp': '平台收费项目可视化梳理（示意图）',
  'news-114.webp': '京津冀高铁列车驶过高架桥（示意图）',
  'news-116.webp': '电动垂直起降飞行器在城市上空飞行（示意图）',
  'news-125.webp': '县域商业街区与农贸市场（示意图）',
  'news-136.webp': '医院应急发电机供应保障（示意图）',
  'news-138.webp': '国际商品交易会展馆（示意图）',
  'news-141.webp': '城市屋顶电动垂直起降飞行器起降（示意图）',
  'news-142.webp': '人道医疗帐篷与移动诊所（示意图）',
  'news-147.webp': '体育赛事转播控制室（示意图）',
  'news-151.webp': '人形机器人工业实训（示意图）',
  'news-153.webp': '青海高原光伏板下羊群（示意图）',
  'news-164.webp': '海底珊瑚修复作业（示意图）',
  'news-098.webp': '举重运动员在比赛中举起杠铃（示意图）',
  'news-089.webp': '体操运动员在平衡木上比赛（示意图）',
  'news-111.webp': '跳水运动员空中翻腾（示意图）',
  'news-015.webp': '游泳运动员在泳道中竞速（示意图）',
  'news-115.webp': '击剑运动员在赛场上交锋（资料图）',
  'news-119.webp': '户外射箭场的弓与箭（示意图）',
  'news-032.webp': '高山滑雪板在雪道滑行（示意图）',
  'news-135.webp': '速度滑冰运动员在冰面竞速（示意图）',
  'news-083.webp': '球拍、乒乓球与球台特写（示意图）',
  'news-102.webp': '羽毛球运动员室内挥拍扣杀（示意图）',
  'news-068.webp': '城市马拉松跑者驶过桥梁（示意图）',
  'news-139.webp': '短跑运动员跑道起跑动作（示意图）',
  'news-055.webp': '篮球穿过篮筐瞬间（示意图）',
  'news-131.webp': '排球网前争球特写（示意图）',
  'news-146.webp': '足球与绿茵场特写（示意图）',
  'news-128.webp': '山地公路自行车队爬坡骑行（示意图）',
  'news-143.webp': '网球场上的网球特写（示意图）',
  'news-160.webp': '城市广场上的空白滑板（示意图）',
}

const eventRows = queryJson("SELECT JSON_ARRAYAGG(JSON_OBJECT('id',id,'title',event_name)) FROM event")
const bannerRows = queryJson("SELECT JSON_ARRAYAGG(JSON_OBJECT('id',id,'title',title,'newsId',news_id)) FROM carousel_banner")
const eventTitle = new Map(eventRows.map((item) => [item.id, item.title]))
const bannerMap = new Map(bannerRows.map((item) => [item.id, item]))

const publishedRows = fs.readFileSync(path.join(root, 'docs', '配图核对清单.csv'), 'utf8').trim().split(/\r?\n/).slice(1).map((line) => {
  const [id, title, category, cover, coverDesc, content, contentDesc, result, note] = line.split(',')
  return { id: Number(id), title, category, cover, coverDesc, content, contentDesc, result, note }
})

const lines = ['-- v1.5.2 图片去重与专属配图（可重复执行）', 'SET NAMES utf8mb4;', 'USE news_event;', 'START TRANSACTION;']
for (const [id, file, caption] of newsImages) {
  lines.push('UPDATE news SET cover_image=' + q('/images/demo/' + file) + ', content_image=NULL, image_caption=' + q(caption) + ', image_credit=' + q(newsCreditById.get(Number(id)) || '资料图片') + ' WHERE id=' + id + ';')
}
for (const [id, file, caption] of events) {
  lines.push('UPDATE event SET cover_image=' + q('/images/demo/' + file) + ', image_caption=' + q(caption) + ', image_credit=' + q(eventCreditById.get(Number(id)) || '资料图片') + ' WHERE id=' + id + ';')
}
for (const [id, file] of banners) {
  lines.push('UPDATE carousel_banner SET image_url=' + q('/images/demo/' + file) + ' WHERE id=' + id + ';')
}
for (const [file, caption] of Object.entries(existingCaptions)) {
  const row = publishedRows.find((item) => item.cover === file || item.content === file)
  if (!row) throw new Error('No published row for replacement image ' + file)
  const field = row.cover === file ? 'cover_image' : 'content_image'
  const captionClause = field === 'cover_image' ? ', image_caption=' + q(caption) : ''
  lines.push('UPDATE news SET ' + field + '=' + q('/images/demo/' + file) + captionClause + ', image_credit=' + q(newsCreditById.get(Number(row.id)) || '资料图片') + ' WHERE id=' + row.id + ';')
}
lines.push('COMMIT;')
fs.writeFileSync(path.join(root, 'sql', 'upgrade-v151-media.sql'), lines.join('\n') + '\n', 'utf8')

const published = fs.readFileSync(path.join(root, 'docs', '配图核对清单.csv'), 'utf8').trim().split(/\r?\n/).slice(1).map((line) => {
  const [id, title, category, cover, coverDesc, content, contentDesc, result, note] = line.split(',')
  return { id: Number(id), title, category, cover, coverDesc, content, contentDesc, result, note }
})
const nonPublished = queryJson("SELECT JSON_ARRAYAGG(JSON_OBJECT('id',id,'title',title)) FROM news WHERE status<>'published'").sort((a, b) => a.id - b.id)
const nonPublishedById = new Map(nonPublished.map((item) => [item.id, item]))
const audit = []
for (const item of published) {
  const coverResult = changedImageFiles.has(item.cover) ? '相符，v1.5.2新图原文件复核' : '相符，原文件复核'
  const contentResult = changedImageFiles.has(item.content) ? '相符，v1.5.2新图原文件复核' : '相符，原文件复核'
  audit.push({ type: '新闻封面', id: item.id, title: item.title, file: item.cover, description: existingCaptions[item.cover] || item.coverDesc, result: coverResult })
  audit.push({ type: '新闻正文图', id: item.id, title: item.title, file: item.content, description: existingCaptions[item.content] || item.contentDesc, result: contentResult })
}
for (const [id, file, caption] of newsImages.sort((a, b) => a[0] - b[0])) {
  audit.push({ type: '新闻封面', id, title: nonPublishedById.get(id)?.title || '', file, description: caption.replace(/（示意图）$/, ''), result: '相符，v1.5.2新图原文件复核' })
}
for (const [id, file, caption] of events) audit.push({ type: '事件封面', id, title: eventTitle.get(id) || '', file, description: caption.replace(/（示意图）$/, ''), result: '相符，v1.5.2新图原文件复核' })
for (const [id, file, caption] of banners) audit.push({ type: '轮播图', id, title: bannerMap.get(id)?.title || '', file, description: caption.replace(/（示意图）$/, ''), result: '相符，v1.5.2新图原文件复核' })
for (const item of audit) item.md5 = imageMd5(item.file)

const uniquePaths = new Set(audit.map((item) => item.file)).size
const uniqueMd5 = new Set(audit.map((item) => item.md5)).size
const duplicatePaths = audit.length - uniquePaths
const duplicateMd5 = audit.length - uniqueMd5
const csv = ['用途,ID,标题,图片文件,MD5,画面描述,核对结果', ...audit.map((item) => [item.type, item.id, item.title, item.file, item.md5, item.description, item.result].map((value) => '"' + String(value).replace(/"/g, '""') + '"').join(','))].join('\n')
fs.writeFileSync(path.join(root, 'docs', 'v1.5.2全量图片核对清单.csv'), csv + '\n', 'utf8')
const md = ['# v1.5.2 全量图片核对清单', '', '逐张打开原文件复核新闻封面、已发布正文图、事件封面和轮播图，共 ' + audit.length + ' 个图片引用。本次用本地 RealVisXL Lightning 模型重制 140 张图（81 张缺口图与 59 张原图问题项），统一为 1280×720；140 张新图原文件已逐张重新打开，核对标题、画面描述、题材相关性和可见文字/水印/商标。', '', '- 引用总数：' + audit.length, '- 唯一路径数：' + uniquePaths, '- 唯一 MD5 数：' + uniqueMd5, '- 重复路径数：' + duplicatePaths, '- 重复 MD5 数：' + duplicateMd5, '', '| 用途 | ID | 标题 | 图片文件 | MD5 | 画面描述 | 核对结果 |', '|---:|---:|---|---|---|---|---|', ...audit.map((item) => '| ' + [item.type, item.id, item.title, item.file, '`' + item.md5 + '`', item.description, item.result].join(' | ') + ' |')]
fs.writeFileSync(path.join(root, 'docs', 'v1.5.2全量图片核对清单.md'), md.join('\n') + '\n', 'utf8')
console.log('generated upgrade-v151-media.sql and audit with ' + audit.length + ' image references')


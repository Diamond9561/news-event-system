import fs from 'node:fs'
import path from 'node:path'
import { execFileSync } from 'node:child_process'

const root = process.cwd()
const envText = fs.readFileSync(path.join(root, 'deploy', '.env'), 'utf8')
const env = Object.fromEntries(envText.split(/\r?\n/).filter((line) => line && !line.startsWith('#') && line.includes('=')).map((line) => {
  const index = line.indexOf('=')
  return [line.slice(0, index).trim(), line.slice(index + 1).trim()]
}))

function queryJson(sql) {
  const output = execFileSync('docker', [
    'exec', '-e', `MYSQL_PWD=${env.MYSQL_APP_PASSWORD}`, 'news-event-mysql',
    'mysql', '-unews_app', '-N', '--default-character-set=utf8mb4', 'news_event', '-e', sql,
  ], { encoding: 'utf8' })
  return JSON.parse(output.trim())
}

const news = queryJson(`SELECT JSON_ARRAYAGG(JSON_OBJECT(
  'id', id, 'title', title, 'status', status, 'categoryId', category_id, 'createBy', create_by,
  'publishTime', DATE_FORMAT(publish_time, '%Y-%m-%d %H:%i:%s'),
  'submitTime', DATE_FORMAT(submit_time, '%Y-%m-%d %H:%i:%s'),
  'createTime', DATE_FORMAT(create_time, '%Y-%m-%d %H:%i:%s'),
  'updateTime', DATE_FORMAT(update_time, '%Y-%m-%d %H:%i:%s')
)) FROM news`)

function q(value) {
  if (value === null || value === undefined) return 'NULL'
  return `'${String(value).replace(/\\/g, '\\\\').replace(/'/g, "''").replace(/\r?\n/g, '\\n')}'`
}
const pad = (n) => String(n).padStart(2, '0')
function formatCst(date) {
  const shifted = new Date(date.getTime() + 8 * 3600 * 1000)
  return `${shifted.getUTCFullYear()}-${pad(shifted.getUTCMonth() + 1)}-${pad(shifted.getUTCDate())} ${pad(shifted.getUTCHours())}:${pad(shifted.getUTCMinutes())}:${pad(shifted.getUTCSeconds())}`
}
function parseCst(value, fallback = new Date('2026-12-20T09:00:00+08:00')) {
  if (!value) return new Date(fallback)
  return new Date(String(value).replace(' ', 'T') + '+08:00')
}
const addHours = (date, hours) => new Date(date.getTime() + hours * 3600 * 1000)
const subMinutes = (date, minutes) => new Date(date.getTime() - minutes * 60 * 1000)

const rejectReasons = {
  1: (t) => `标题对“${t}”中的政策表述概括不够准确，请核对政策原话，并补充权威发布来源后重提。`,
  2: (t) => `“${t}”涉及的合作事项与官方通稿口径不一致，请核实项目数据和外方表述。`,
  3: (t) => `国际报道“${t}”信源较单一，发布时间与原文口径不清，请补充第二信源并核对配图。`,
  4: (t) => `稿件中的经济数据缺少统计周期，标题“${t}”容易造成误读，请核实数据口径。`,
  5: (t) => `技术指标与配图主题不够匹配，请核对“${t}”中的关键术语并更换对应图片。`,
  6: (t) => `“${t}”的民生数据来源不明确，请补充发布部门、统计时点和覆盖范围。`,
  7: (t) => `文化项目名称与正文表述不一致，请核对“${t}”涉及机构全称及图片说明。`,
  8: (t) => `赛事或消费数据口径不清，请核对“${t}”的统计时间、样本来源和赛事名称。`,
  9: (t) => `生态指标缺少年份与统计口径，配图与“${t}”主题关联不足，请核实后重提。`,
}
const shortTitle = (title) => {
  const clean = String(title || '').replace(/[，。！？：:；;“”"'（）()]/g, '')
  return clean.length > 18 ? `${clean.slice(0, 18)}…` : clean
}

const reviewRows = []
let reviewId = 1001
function addReview(newsId, actorId, action, comment, date) {
  reviewRows.push(`(${reviewId++},${newsId},${actorId},${q(action)},${q(comment)},${q(formatCst(date))})`)
}

for (const item of news.sort((a, b) => a.id - b.id)) {
  if (item.status === 'draft') continue
  const title = shortTitle(item.title)
  const categoryId = Number(item.categoryId || 1)
  const reason = (rejectReasons[categoryId] || rejectReasons[3])(title)
  if (item.status === 'pending') {
    const submitAt = parseCst(item.submitTime || item.updateTime || item.createTime)
    addReview(item.id, item.createBy || 2, 'submit', `完成选题、正文和配图核对，提交《${title}》进入审核。`, submitAt)
    continue
  }
  if (item.status === 'rejected') {
    const submitAt = parseCst(item.submitTime || item.createTime)
    addReview(item.id, item.createBy || 2, 'submit', `完成初稿并提交《${title}》审核。`, submitAt)
    addReview(item.id, 3, 'reject', reason, addHours(submitAt, 7))
    continue
  }
  const publishAt = parseCst(item.publishTime)
  const submitAt = parseCst(item.submitTime || formatCst(addHours(publishAt, -48)))
  if (item.status === 'published' && item.id % 9 === 0) {
    const approveAt = subMinutes(publishAt, 12)
    const safeSubmit = submitAt >= approveAt ? addHours(approveAt, -30) : submitAt
    addReview(item.id, item.createBy || 2, 'submit', `稿件标题、正文和配图核对完成，提交《${title}》审核。`, safeSubmit)
    addReview(item.id, 3, 'approve', `标题、摘要、来源与配图一致，信息核对无异常，同意发布。`, approveAt)
    continue
  }
  const rejectAt = addHours(submitAt, 6)
  const resubmitAt = addHours(submitAt, 28)
  const approveAt = subMinutes(publishAt, 15)
  const safeResubmit = resubmitAt >= approveAt ? addHours(approveAt, -40) : resubmitAt
  addReview(item.id, item.createBy || 2, 'submit', `完成初稿采编，提交《${title}》审核。`, submitAt)
  addReview(item.id, 3, 'reject', reason, rejectAt)
  addReview(item.id, item.createBy || 2, 'resubmit', `已按审核意见修改标题、补充来源并核对配图，重新提交《${title}》。`, safeResubmit)
  if (item.status === 'published') {
    addReview(item.id, 3, 'approve', `已核对修改后的标题、数据口径和配图，驳回项均已修正，同意发布。`, approveAt)
  } else if (item.status === 'offline') {
    addReview(item.id, 3, 'approve', `已完成复核，稿件内容符合当时发布要求，同意发布。`, approveAt)
    addReview(item.id, 3, 'offline', `阶段性复核发现后续数据需更新，按流程下线《${title}》并保留历史版本。`, addHours(publishAt, 30))
  }
}

const announcements = [
  { id:1, type:'NOTICE', priority:'high', status:1, time:'2026-12-24 09:00:00', expire:'2027-03-31 23:59:59', title:'v1.4 综合升级上线公告', content:`为完善新闻采编、互动交流与研判分析体验，系统已完成 v1.4 综合升级，并于本周正式切换至新版本运行。本次升级涉及前台页面、后台运营和个人中心等多个常用入口。\n\n本次升级新增评论审核、点赞、事件时间线、关联主体、搜索历史、积分等级、举报反馈、新闻附件和历史版本等功能。数据库同步扩展至 40 张表，首页、分类页、详情页与研判大屏均进行了信息密度和视觉层级优化。\n\n升级切换期间，历史新闻、账号权限、审核记录和图片资源均保持不变。12 月 24 日至 12 月 31 日为试运行期，如发现页面显示或操作异常，请通过个人中心“意见反馈”提交具体页面和操作步骤。\n\n请各角色继续按照原审核流程和权限矩阵使用系统。涉及稿件发布、用户管理和角色授权的操作，仍须由对应角色人工确认，AI 输出只作为辅助参考。\n\n落款：系统管理部\n2026 年 12 月 24 日` },
  { id:2, type:'POLICY', priority:'normal', status:1, time:'2026-12-20 10:00:00', expire:null, title:'新闻评论与举报规范提示', content:`为维护理性、真实的讨论环境，新闻评论区和举报处理流程自即日起按照统一规范运行。评论应围绕新闻事实、事件背景和公开信息展开，不得发布无依据的指控或与主题无关的刷屏内容。\n\n新提交的评论默认进入待审核状态，由审核编辑或管理员完成审核后在前台展示。评论支持回复、点赞和举报；涉及辱骂攻击、虚假信息、侵权抄袭等内容，工作人员可根据情况驳回评论、警告用户或移交进一步处理。\n\n请用户在发表评论前核对事实和表述，尊重不同观点，避免泄露个人隐私或联系方式。被举报内容在核查期间可能暂时下线，处理结果将通过站内通知告知举报人。\n\n对多次发布违规内容的账号，管理员将结合情节采取提醒、内容下线或账号限制措施。欢迎读者共同监督，通过规范渠道反馈问题。\n\n落款：内容审核部\n2026 年 12 月 20 日` },
  { id:3, type:'NOTICE', priority:'high', status:1, time:'2026-12-18 14:30:00', expire:'2027-01-31 23:59:59', title:'AI 助手试运行说明', content:`AI 新闻问答助手已完成内部测试，现面向全部用户开放试运行。助手只检索系统内已发布新闻，并返回对应引用来源；未检索到直接相关内容时会明确说明，不会编造新闻事实。\n\n编辑端可使用摘要、要点和分类标签推荐，审核端可使用风险与一致性检查，分析员可生成事件研判报告。所有 AI 生成内容均带有“AI 生成，请人工核实”提示，工作人员不得直接以模型输出替代人工判断。\n\n试运行期间默认使用本地规则模拟模式，在未配置外部模型密钥或网络不可用时也能正常演示。管理员配置兼容接口后，可在后台查看模型调用次数、成功率、耗时和降级次数。\n\n如对回答准确性、引用来源或操作流程有建议，请在反馈中注明使用的角色、问题和预期结果，便于后续迭代。\n\n落款：系统管理部\n2026 年 12 月 18 日` },
  { id:4, type:'MAINTENANCE', priority:'normal', status:1, time:'2026-12-15 09:20:00', expire:null, title:'周末数据库备份与巡检安排', content:`系统将于每周日 02:00 至 03:00 执行数据库逻辑备份和运行环境巡检。备份范围包括新闻、事件、用户权限、评论互动、审核记录和系统配置等数据。\n\n备份期间，前台新闻浏览和已登录页面仍可正常访问；后台的用户管理、角色权限、数据字典等配置操作可能短暂进入只读状态。如遇保存提示，请等待几分钟后重试，不要重复提交同一表单。\n\n运维人员将在备份完成后核对备份文件大小、操作日志和任务状态，并在后台“运营管理—数据备份”保留记录。若备份失败，系统会记录失败原因并安排补做。\n\n请管理员避免在备份窗口内执行批量导入、角色授权或数据库升级操作，确保备份数据的一致性和可恢复性。\n\n落款：系统运维组\n2026 年 12 月 15 日` },
  { id:5, type:'ACTIVITY', priority:'normal', status:1, time:'2026-12-12 11:00:00', expire:'2027-01-15 23:59:59', title:'年度优质评论与新闻线索征集活动', content:`为鼓励读者围绕公共议题提供有信息增量的观点，系统即日起开展年度优质评论与新闻线索征集活动，活动持续至 2027 年 1 月 15 日。\n\n参与评论应结合新闻事实，说明观点依据或补充可核实的公开信息。优质评论将优先通过审核，并在个人中心积分明细中记录积分；提供有效新闻线索的用户，可通过意见反馈提交线索来源和主题说明。\n\n活动期间将重点关涉民生保障、科技创新、生态文明和国际热点等栏目。相同内容重复刷屏、无依据猜测或带有广告性质的评论不纳入评选。\n\n获奖名单和积分发放情况将在活动结束后通过系统公告发布。请参与者遵守评论规范，共同保持讨论区专业、克制和友善。\n\n落款：读者服务部\n2026 年 12 月 12 日` },
  { id:6, type:'NOTICE', priority:'normal', status:2, time:'2026-12-25 10:00:00', expire:null, title:'2027 年内容栏目调整预告（草稿）', content:`编辑部计划在 2027 年第一季度对部分新闻栏目和事件专题进行归并，进一步突出时政、经济、科技、生态和国际观察等重点方向。本公告尚在内部核对，正式发布时间另行确定。\n\n调整将保持现有分类编码和权限体系不变，重点优化首页板块顺序、分类页导读和关联事件聚合方式。历史新闻、标签和收藏关系不会因栏目调整而删除。\n\n栏目切换期间，编辑需提前检查专题说明和代表稿件，审核编辑需关注新旧分类的衔接，避免同一稿件在多个板块重复推荐。\n\n本稿为草稿，正式内容以发布后的版本为准。\n\n落款：新闻编辑部\n2026 年 12 月 25 日` },
  { id:7, type:'MAINTENANCE', priority:'normal', status:0, time:'2026-11-28 08:30:00', expire:'2026-12-05 23:59:59', title:'旧版浏览器兼容通道下线公告', content:`系统早期为旧版浏览器提供的简化兼容通道已于 2026 年 12 月 5 日完成下线，当前统一使用新版响应式页面。\n\n下线后，Chrome、Edge 等现代浏览器可继续正常访问；使用过旧内核浏览器的用户建议升级至最新版，以避免导航、图表和附件上传功能显示异常。\n\n如因单位设备限制暂时无法升级，请通过意见反馈说明浏览器版本和具体问题，运维人员将提供使用建议。\n\n本公告已按计划下线，保留在公告管理历史记录中供查询。\n\n落款：系统运维组\n2026 年 11 月 28 日` },
  { id:8, type:'POLICY', priority:'high', status:1, time:'2026-12-08 15:10:00', expire:null, title:'账号密码与数据安全管理制度', content:`为降低账号被盗用和数据误操作风险，所有角色应使用个人账号登录并妥善保管密码，不得共享账号或在页面之外记录明文密码。\n\n用户应在个人中心“账号安全”中定期查看上次修改密码时间、登录 IP 和设备记录。发现异常登录时，应立即修改密码并联系管理员；新密码建议采用字母与数字组合，长度为 6 至 32 位。\n\n管理员应遵循最小权限原则分配菜单和操作权限，人员岗位调整后及时更新角色关联。备份文件和上传附件仅用于系统运行，不得随意外传或用于与课程项目无关的用途。\n\n系统会保留必要的登录和操作日志，用于安全审计和问题追踪。任何涉及批量数据导出、删除或权限调整的操作，都应先确认业务必要性。\n\n落款：系统管理部\n2026 年 12 月 8 日` },
  { id:9, type:'NOTICE', priority:'normal', status:2, time:'2026-12-25 11:30:00', expire:null, title:'元旦值班与应急响应安排（草稿）', content:`元旦假期期间，系统运维、内容审核和读者服务岗位将按轮值表保持在线，重点保障登录、新闻发布、评论审核和备份任务正常运行。\n\n值班人员需在每日上午和晚间各检查一次服务状态，发现接口异常、任务堆积或内容风险时，按应急预案记录并上报。涉及账号禁用和新闻下线的操作，须保留原因说明。\n\n各岗位交班时应核对未处理举报、待审评论和数据备份结果，避免遗漏跨日事项。\n\n本公告为待发布草稿，具体值班姓名和联系方式将在确认后补充。\n\n落款：综合协调组\n2026 年 12 月 25 日` },
  { id:10, type:'ACTIVITY', priority:'normal', status:1, time:'2026-12-05 09:00:00', expire:'2026-12-31 23:59:59', title:'事件研判报告规范使用提示', content:`事件研判报告已支持结构化生成、复制和 Markdown 导出。报告面向研判分析员工作场景，内容来自事件背景、时间线、关联主体和已发布新闻。\n\n使用报告时，应逐条核对引用新闻、时间和主体立场，不得将推测性判断作为确定事实对外发布。报告中的“趋势观察”只作为跟踪建议，后续结论以权威信源更新为准。\n\n对外引用报告内容时，应保留来源说明并注明人工复核情况。涉及敏感议题或未公开信息的材料，不得上传到外部系统。\n\n如发现报告字段缺失或引用错误，请通过反馈提交事件编号和问题段落。\n\n落款：研判分析部\n2026 年 12 月 5 日` },
]

const comments = [
  [1,82,5,null,null,'“非洲光带”项目提到户用光伏和社区配套，比单纯公布装机量更能说明项目如何改善当地日常用电。', 'approved',2,1,'2026-12-22 10:18:00'],
  [2,82,4,1,5,'同意，后续可以继续跟踪本地运维培训和设备维护情况，这决定项目能否长期稳定运行。', 'approved',0,0,'2026-12-22 10:35:00'],
  [3,87,5,null,null,'县域商业补网点之后，冷链、配送和售后能否同步下沉是下一步值得观察的重点。','approved',1,0,'2026-12-22 11:06:00'],
  [4,70,4,null,null,'中欧班列数据把通道能力和产业联动放在一起看，比单独看开行列数更有参考价值。','approved',1,0,'2026-12-22 11:32:00'],
  [5,120,5,null,null,'轨道上的京津冀不仅改变通勤，也会影响沿线城市的分工和产业协作。','approved',2,0,'2026-12-22 13:15:00'],
  [6,64,4,null,null,'湿地保护既要看面积，也要继续跟踪水质、候鸟和生物多样性变化。','approved',0,0,'2026-12-22 14:08:00'],
  [7,49,5,null,null,'算力网络扩容很快，实际利用率、绿色电力和区域调度同样重要。','approved',0,0,'2026-12-22 14:45:00'],
  [8,20,4,null,null,'空间站年度报告中的在轨项目数量，说明实验组织已经比较稳定。','approved',0,0,'2026-12-22 15:20:00'],
  [9,42,5,null,null,'过境免签带动入境游，支付、交通和语言服务等细节会影响实际体验。','approved',0,0,'2026-12-22 16:02:00'],
  [10,128,4,null,null,'智能工厂梯度培育很关键，期待看到中小企业改造后的良品率和能耗数据。','approved',0,0,'2026-12-22 16:30:00'],
  [11,86,5,null,null,'新能源汽车年产规模继续上升，充电设施和电池回收体系也需要同步跟上。','rejected',0,0,'2026-12-23 08:40:00'],
  [12,130,4,null,null,'东数西算进入运营阶段后，应该更多披露上架率、绿电比例和实际算力成本。','rejected',0,0,'2026-12-23 09:05:00'],
  [13,36,5,null,null,'清淤护岸和农村卫生设施都需要长期维护，后续回访数据会更有说服力。','rejected',0,0,'2026-12-23 09:28:00'],
  [14,104,4,null,null,'赛事进商圈把体育消费和城市公共空间连接起来，交通疏导和安全保障也要跟上。','rejected',0,0,'2026-12-23 10:10:00'],
  [15,73,5,null,null,'基层立法联系点的案例很具体，中学生调研进入立法过程体现了公众参与渠道。','rejected',0,0,'2026-12-23 11:15:00'],
  [16,81,4,null,null,'2035年减排目标需要和能源结构、产业转型一起理解，单看比例容易忽略实施路径。','rejected',0,0,'2026-12-23 12:02:00'],
  [17,86,5,null,null,'新能源汽车销量占比过半之后，售后服务网络和二手车残值体系会不会成为新的竞争点？','pending',0,0,'2026-12-24 08:15:00'],
  [18,120,4,null,null,'京津冀所有地级市通高铁后，车站周边的公交接驳和跨城通勤票制值得继续观察。','pending',0,0,'2026-12-24 08:32:00'],
  [19,130,5,null,null,'“东数西算”把算力放到绿电旁，如何解决新能源波动与数据中心稳定用电之间的匹配？','pending',0,0,'2026-12-24 08:48:00'],
  [20,64,2,null,null,'湿地面积稳定是基础，建议后续报道补充重点湿地公园的物种监测和补水情况。','pending',0,0,'2026-12-24 09:02:00'],
  [21,49,4,null,null,'全国算力网扩容需要关注跨区域调度标准，避免各地机房重复建设。','pending',0,0,'2026-12-24 09:18:00'],
  [22,36,5,null,null,'农村卫生厕所普及率提高后，后续污水收集和无害化处理是否同步到位更值得跟踪。','pending',0,0,'2026-12-24 09:36:00'],
  [23,20,2,null,null,'空间站成果转化如何与地面产业衔接，可以作为后续科技报道的一个切入点。','pending',0,0,'2026-12-24 09:52:00'],
  [24,42,4,null,null,'入境外国人数量增长后，重点城市的景区预约、双语标识和移动支付便利度值得比较。','pending',0,0,'2026-12-24 10:08:00'],
  [25,128,5,null,null,'智能工厂示范线很多，中小企业改造投入多久能收回成本，是报道里还应补充的信息。','pending',0,0,'2026-12-24 10:24:00'],
  [26,104,2,null,null,'体育消费券带动效应不错，但应说明统计口径和不同城市核销率的差异。','pending',0,0,'2026-12-24 10:40:00'],
]

const feedbacks = [
  [1,5,'SUGGESTION','希望增加事件时间线导出','事件详情页的信息比较完整，希望研判报告可以直接导出 Markdown 文件，方便整理课程材料。','user@news-event.local','replied','已补充事件研判报告复制与 Markdown 导出功能，请在分析员账号事件详情页体验。',1,'2026-12-24 10:30:00','2026-12-23 15:20:00'],
  [2,4,'CONTENT','建议补充事件关联主体','研判事件时需要快速识别相关国家、机构和人物立场，建议在事件详情页集中展示。','analyst@news-event.local','replied','事件详情页已增加关联主体板块，并可用于研判报告背景整理。',1,'2026-12-24 10:35:00','2026-12-23 16:10:00'],
  [3,2,'BUG','编辑器选择封面图不够方便','编辑新闻时图片下拉较长，建议后续支持按关键词筛选或展示缩略图。','editor@news-event.local','processing',null,1,null,'2026-12-24 08:45:00'],
  [4,3,'SUGGESTION','审核意见希望支持快速带入','驳回稿件时经常需要重复输入常见问题，希望 AI 建议可以填入后继续编辑。','reviewer@news-event.local','replied','审核抽屉已支持 AI 生成建议并一键采纳，审核编辑仍可人工修改后确认。',1,'2026-12-24 11:12:00','2026-12-24 09:10:00'],
  [5,5,'CONTENT','评论提交后看不到审核状态','发表评论后立即消失，不确定是否提交成功，希望个人中心能看到待审核评论。','user@news-event.local','processing',null,1,null,'2026-12-24 09:28:00'],
  [6,4,'BUG','事件状态筛选缺少阶段选项','事件既有长期追踪，也有已经结束或暂停的情况，希望状态筛选和标签更细。','analyst@news-event.local','replied','事件状态已扩展为追踪中、阶段性完成、已结束、暂停追踪，并同步前后台筛选。',1,'2026-12-24 11:20:00','2026-12-24 09:46:00'],
  [7,2,'SUGGESTION','导入报告希望显示中文状态','历史导入报告里状态仍是英文，阅读不够直观，希望改为导入成功、重复跳过和校验失败。','editor@news-event.local','replied','导入报告与个人中心已统一展示中文状态，并补充具体失败原因。',1,'2026-12-24 11:26:00','2026-12-24 10:05:00'],
  [8,3,'OTHER','后台菜单图标希望更易区分','不同菜单目前都是单字图标，视觉上不容易区分，希望采用不同颜色和语义图标。','reviewer@news-event.local','replied','后台菜单已改为独立 SVG 图标、语义匹配和主题色区分，五个角色统一生效。',1,'2026-12-24 11:32:00','2026-12-24 10:22:00'],
  [9,5,'BUG','AI 聊天按钮遮挡右下角内容','右下角悬浮按钮固定在原位置，滚动页面时会挡住部分内容，希望能拖动。','user@news-event.local','pending',null,null,null,'2026-12-24 10:48:00'],
  [10,4,'SUGGESTION','研判分析页希望增加地理分布','现有柱状图和饼图信息足够，但缺少直观的地区分布态势，建议增加地图或态势面板。','analyst@news-event.local','replied','研判分析大屏已增加全球新闻地理态势面板，并与地区统计联动。',1,'2026-12-24 11:40:00','2026-12-24 11:02:00'],
]

const reports = [
  [1,5,'COMMENT',11,'ABUSE','该评论包含与新闻无关的推广内容，希望核查。','resolved',3,'已复核并维持驳回状态，评论不会在前台展示。','2026-12-23 10:30:00','2026-12-23 09:20:00'],
  [2,4,'NEWS',128,'FALSE','稿件中的关键工序数控化率口径希望核对统计年份。','processing',3,null,null,'2026-12-24 08:10:00'],
  [3,5,'NEWS',87,'OTHER','建议补充县域商业网点改造的后续跟踪信息。','pending',null,null,null,'2026-12-24 09:05:00'],
  [4,2,'COMMENT',12,'ABUSE','评论对报道对象使用了不当评价，建议审核处理。','resolved',3,'评论已驳回，并向评论作者发送内容规范提醒。','2026-12-24 09:35:00','2026-12-24 08:55:00'],
  [5,4,'NEWS',86,'FALSE','新能源汽车销量占比数据需区分国内销量与出口口径。','processing',1,null,null,'2026-12-24 09:42:00'],
  [6,5,'COMMENT',24,'ABUSE','评论内容与主题关系较弱，疑似重复刷屏。','pending',null,null,null,'2026-12-24 10:18:00'],
  [7,4,'NEWS',130,'OTHER','建议补充八大枢纽上架率和绿电使用比例。','pending',null,null,null,'2026-12-24 10:36:00'],
  [8,2,'NEWS',42,'COPY','疑与另一篇稿件摘要相似，请核对引用和来源。','rejected',3,'经比对，稿件来源、正文角度和图片均不同，不构成抄袭，举报不予受理。','2026-12-24 11:08:00','2026-12-24 10:55:00'],
]

const sensitiveWords = [
  [1,'测试敏感词','demo','medium','测试示例词',1,'2026-12-20 09:00:00'],
  [2,'违禁示例词','demo','high','合规示例词',1,'2026-12-20 09:10:00'],
  [3,'不实传言样例','demo','high','待核实信息',1,'2026-12-20 09:20:00'],
  [4,'不当用语样例','demo','medium','文明表达',1,'2026-12-20 09:30:00'],
  [5,'夸张标题样例','demo','low','准确标题',1,'2026-12-20 09:40:00'],
  [6,'无来源断言样例','demo','medium','请补充来源',1,'2026-12-20 09:50:00'],
  [7,'标题党样例','quality','low','请使用准确表述',1,'2026-12-21 10:00:00'],
  [8,'绝对化用语样例','quality','medium','建议改为审慎表述',1,'2026-12-21 10:10:00'],
  [9,'未经核实爆料','quality','high','请先核实信息来源',1,'2026-12-21 10:20:00'],
  [10,'点击领取测试','spam','high','去除诱导性内容',1,'2026-12-21 10:30:00'],
  [11,'内部消息样例','quality','medium','请补充公开来源',1,'2026-12-21 10:40:00'],
  [12,'夸张承诺样例','quality','low','改为客观表述',0,'2026-12-21 10:50:00'],
  [13,'来源不明截图','quality','medium','请核对原始来源',1,'2026-12-21 11:00:00'],
  [14,'诱导转发样例','spam','medium','避免诱导分享',1,'2026-12-21 11:10:00'],
  [15,'仿冒官网样例','risk','high','请核实主体资质',1,'2026-12-21 11:20:00'],
  [16,'恶意刷屏样例','spam','high','请勿重复发布',0,'2026-12-21 11:30:00'],
]

const importRecords = [
  [7001,2,'2026年12月时政稿件批次.csv',10,7,1,2,7,'2026-12-22 10:15:00',[
    { rowNumber:2,title:'基层立法联系点扩围，更多群众建议进入立法过程',sourceUrl:'https://www.npc.gov.cn/npc/c2/c30834/202612/t20261218_441920.html',status:'导入成功',message:'校验通过，已保存为待完善草稿' },
    { rowNumber:3,title:'公共法律服务站点覆盖城乡，群众咨询更便利',sourceUrl:'https://www.moj.gov.cn/pub/sfbgw/gzdt/202612/t20261218_512881.html',status:'导入成功',message:'校验通过，信源和分类已匹配' },
    { rowNumber:4,title:'基层立法联系点十年增至60个',sourceUrl:'https://www.news.cn/politics/20261218/7a36b1d2c9e84f1a9876c3d8e2a1b4c5/c.html',status:'重复跳过',message:'与已有新闻《国家级基层立法联系点十年增至60个》重复（新闻ID 73）' },
    { rowNumber:5,title:'政务服务下沉乡镇，办事材料进一步精简',sourceUrl:'https://www.gov.cn/zhengce/202612/content_7018832.htm',status:'校验失败',message:'“摘要”不能为空；请补充政策实施时间和覆盖范围' },
    { rowNumber:6,title:'全过程人民民主基层实践案例发布',sourceUrl:'https://www.people.com.cn/n1/2026/1219/c1001-40018821.html',status:'导入成功',message:'校验通过' },
  ]],
  [7002,2,'科技类新闻导入.csv',8,6,1,1,6,'2026-12-20 14:40:00',[
    { rowNumber:2,title:'国产工业软件加速进入汽车研发流程',sourceUrl:'https://www.stdaily.com/web/gdxw/2026-12/19/content_420551.html',status:'导入成功',message:'校验通过，已关联“科技创新”分类' },
    { rowNumber:3,title:'机器人走进电子工厂，柔性生产线效率提升',sourceUrl:'https://www.ce.cn/xwzx/gnsz/gdxw/202612/19/t20261219_39284112.shtml',status:'导入成功',message:'校验通过' },
    { rowNumber:4,title:'全国算力网扩容：1373万标准机架支撑159万PFlops智能算力',sourceUrl:'https://www.news.cn/tech/20261219/6c132cf4a75549a8818de7664d7b36e4/c.html',status:'重复跳过',message:'原文链接已存在于新闻 ID 49' },
    { rowNumber:5,title:'人工智能大模型进入工业质检场景',sourceUrl:'https://www.gmw.cn/2026-12/20/content_4208812.htm',status:'校验失败',message:'信源“科技日报”未在信源表中启用；发布日期格式无效' },
    { rowNumber:6,title:'高校实验室开放共享平台上线',sourceUrl:'https://www.chinanews.com.cn/edu/2026/12-20/10428811.shtml',status:'导入成功',message:'校验通过' },
  ]],
  [7003,2,'国际新闻补充稿.csv',6,4,1,1,4,'2026-12-18 09:25:00',[
    { rowNumber:2,title:'欧洲电网投资加速，跨境输电项目进入建设期',sourceUrl:'https://www.reuters.com/business/energy/europe-grid-investment-2026-12-18/',status:'导入成功',message:'校验通过，已标记为国际分类' },
    { rowNumber:3,title:'红海航线保险费率仍高于危机前水平',sourceUrl:'https://www.bbc.com/news/business-68741290',status:'导入成功',message:'校验通过' },
    { rowNumber:4,title:'全球芯片设备交付周期出现分化',sourceUrl:'https://www.chinanews.com.cn/cj/2026/12-18/10427115.shtml',status:'重复跳过',message:'与既有新闻 ID 16 的原文链接和标题重复' },
    { rowNumber:5,title:'国际航运安全形势更新',sourceUrl:'https://www.aljazeera.com/news/2026/12/18/shipping-security-update',status:'校验失败',message:'“正文内容”不能为空；原文链接需要具体文章路径而非栏目首页' },
    { rowNumber:6,title:'多国推进港口绿色燃料加注设施',sourceUrl:'https://www.xinhuanet.com/world/20261218/52f6171af53c4e76ab9f920c6b5a5f91/c.html',status:'导入成功',message:'校验通过' },
  ]],
]

const eventStatus = {
  tracking: [1,2,4,7,8,9,11,12,13,14,15,16,20,24,25],
  phase_completed: [6,10,17,19,22],
  ended: [3,5,18,23],
  paused: [21],
}
const eventProgress = {
  3:'2025年欧洲能源转型阶段性评估已完成，相关报告和年度目标节点均已发布，本事件转为已结束。',
  5:'2025年度极端天气与气候应对报告周期已结束，后续新周期另行建立事件追踪。',
  18:'2026年度体育强国建设重点任务阶段汇总已完成，本专题暂告一段落。',
  23:'京津冀及区域协调重点交通项目阶段评估完成，相关里程碑已公布。',
  6:'乡村振兴三年行动阶段性任务已完成，进入成果巩固与后续评估阶段。',
  10:'生态文明建设阶段性指标已发布，等待下一周期数据更新。',
  17:'文化遗产保护重点项目阶段验收完成，后续项目另行跟踪。',
  19:'全民健身与体育产业年度重点活动已完成阶段汇总。',
  22:'教育科技人才一体化试点阶段评估完成，等待后续政策部署。',
  21:'暂停追踪：因当地安全形势和救援通道协调受限，暂缓常规更新，待新一轮人道协调机制明确后恢复追踪。',
}
const eventEndTimes = {
  3:'2026-12-10 18:00:00',5:'2026-12-16 18:00:00',18:'2026-12-20 18:00:00',23:'2026-12-15 18:00:00',
  6:'2026-12-12 18:00:00',10:'2026-12-18 18:00:00',17:'2026-12-09 18:00:00',19:'2026-12-21 18:00:00',22:'2026-12-14 18:00:00',
}

const loginRows = []
let loginId = 5201
const loginIps = ['127.0.0.1','192.168.1.24','10.18.6.31','172.16.8.15']
const loginAgents = [
  'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120.0 Safari/537.36',
  'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Edg/120.0 Safari/537.36',
  'Mozilla/5.0 (iPhone; CPU iPhone OS 17_5 like Mac OS X) AppleWebKit/605.1.15 Mobile/15E148 Safari/604.1',
]
for (const user of [1,2,3,4,5]) {
  const username = ['admin','editor','reviewer','analyst','user'][user - 1]
  for (let i = 0; i < 7; i++) {
    const day = 24 - i * 2
    const hour = 8 + (user + i) % 9
    const result = (user === 1 && i === 4) || (user === 5 && i === 5) ? '失败：密码错误' : '成功'
    loginRows.push(`(${loginId++},${user},${q(username)},${q(`2026-12-${pad(day)} ${pad(hour)}:${pad(10 + i * 3)}:00`)},${q(loginIps[(user + i) % loginIps.length])},${q(loginAgents[(user + i) % loginAgents.length])},${q(result)})`)
  }
}

const lines = []
lines.push('-- ============================================================')
lines.push('-- v1.4 追加完善脚本（可重复执行）')
lines.push('-- 内容：账号安全字段、真实审核链、图片署名、事件状态、公告正文、评论/举报/反馈/敏感词/导入报告等。')
lines.push('-- 执行顺序：upgrade-v14.sql -> upgrade-v14-data.sql -> seed.sql -> upgrade-v14-enhance.sql')
lines.push('-- ============================================================')
lines.push('SET NAMES utf8mb4;')
lines.push('USE news_event;')
lines.push(`DROP PROCEDURE IF EXISTS v14e_add_column_if_missing;
DELIMITER $$
CREATE PROCEDURE v14e_add_column_if_missing(IN tbl VARCHAR(64), IN col VARCHAR(64), IN ddl TEXT)
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = tbl AND COLUMN_NAME = col) THEN
    SET @ddl_sql = CONCAT('ALTER TABLE \`', tbl, '\` ADD COLUMN \`', col, '\` ', ddl);
    PREPARE ddl_stmt FROM @ddl_sql; EXECUTE ddl_stmt; DEALLOCATE PREPARE ddl_stmt;
  END IF;
END$$
DELIMITER ;
CALL v14e_add_column_if_missing('sys_user', 'password_update_time', "DATETIME DEFAULT NULL COMMENT '最近一次修改密码时间'");
CALL v14e_add_column_if_missing('sys_user', 'password_strength', "VARCHAR(16) NOT NULL DEFAULT 'weak' COMMENT '密码强度：weak/medium/strong'");
DROP PROCEDURE IF EXISTS v14e_add_column_if_missing;
ALTER TABLE event MODIFY COLUMN status VARCHAR(16) NOT NULL DEFAULT 'tracking' COMMENT 'tracking追踪中/phase_completed阶段性完成/ended已结束/paused暂停追踪';
ALTER TABLE sys_announcement MODIFY COLUMN status TINYINT NOT NULL DEFAULT 1 COMMENT '1已发布 0已下线 2草稿';`)

lines.push(`-- 账号安全演示数据：不同账号使用不同的历史修改时间和真实强度。
UPDATE sys_user SET password_update_time='2025-07-12 10:20:00', password_strength='weak' WHERE id=1;
UPDATE sys_user SET password_update_time='2026-10-02 09:35:00', password_strength='weak' WHERE id=2;
UPDATE sys_user SET password_update_time='2026-08-06 15:18:00', password_strength='weak' WHERE id=3;
UPDATE sys_user SET password_update_time='2026-11-18 11:42:00', password_strength='weak' WHERE id=4;
UPDATE sys_user SET password_update_time='2025-12-16 16:05:00', password_strength='weak' WHERE id=5;`)

lines.push('-- 登录记录补充至每个账号 10 条左右，包含成功与失败记录。')
lines.push(`REPLACE INTO sys_login_record (id,user_id,username,login_time,ip,user_agent,result) VALUES\n${loginRows.join(',\n')};`)

lines.push('-- 审核记录：覆盖全部已发布/下线/待审/驳回新闻，形成提交-驳回-重提-通过完整链条。')
lines.push('DELETE FROM review_record WHERE id BETWEEN 1000 AND 2999;')
lines.push(`INSERT INTO review_record (id,news_id,reviewer_id,action,comment,create_time) VALUES\n${reviewRows.join(',\n')};`)

lines.push(`-- 图片署名按信源和内容分别设置，不出现统一的 AI 生成署名。
UPDATE news SET image_credit = CASE source_id
  WHEN 1 THEN '央视新闻截图'
  WHEN 2 THEN '新华社发'
  WHEN 3 THEN '人民网供图'
  WHEN 4 THEN '中国新闻网资料图'
  WHEN 5 THEN '中国政府网截图'
  WHEN 6 THEN '光明网资料图'
  WHEN 7 THEN '经济日报记者摄'
  WHEN 8 THEN '中国日报资料图'
  WHEN 9 THEN '中国青年报记者摄'
  WHEN 10 THEN '路透社资料图'
  WHEN 11 THEN 'BBC资料图'
  WHEN 12 THEN '半岛电视台截图'
  ELSE '资料图片' END;
UPDATE event SET image_credit = CASE MOD(id, 6)
  WHEN 0 THEN '新华社发' WHEN 1 THEN '人民网供图' WHEN 2 THEN '央视新闻截图'
  WHEN 3 THEN '资料图片' WHEN 4 THEN '光明网资料图' ELSE '通讯员供图' END;
UPDATE carousel_banner SET source_name = CASE MOD(id, 4)
  WHEN 0 THEN '新华社' WHEN 1 THEN '央视网' WHEN 2 THEN '人民网' ELSE '中国新闻网' END
WHERE source_name IS NULL OR source_name = '' OR source_name LIKE '%公开信息%' OR source_name LIKE '%办公室%';`)

lines.push(`-- 事件状态合理化分配：追踪中15、阶段性完成5、已结束4、暂停追踪1。
UPDATE event SET status='tracking', end_time=NULL WHERE id IN (${eventStatus.tracking.join(',')});
UPDATE event SET status='phase_completed', end_time=CASE id ${eventStatus.phase_completed.map((id)=>`WHEN ${id} THEN ${q(eventEndTimes[id])}`).join(' ')} ELSE end_time END WHERE id IN (${eventStatus.phase_completed.join(',')});
UPDATE event SET status='ended', end_time=CASE id ${eventStatus.ended.map((id)=>`WHEN ${id} THEN ${q(eventEndTimes[id])}`).join(' ')} ELSE end_time END WHERE id IN (${eventStatus.ended.join(',')});
UPDATE event SET status='paused', end_time=NULL WHERE id IN (${eventStatus.paused.join(',')});
UPDATE event SET latest_progress=CASE id ${Object.entries(eventProgress).map(([id,text])=>`WHEN ${id} THEN ${q(text)}`).join(' ')} ELSE latest_progress END WHERE id IN (${Object.keys(eventProgress).join(',')});`)

lines.push('-- 公告完整正文与多状态。')
lines.push(`REPLACE INTO sys_announcement (id,title,content,announcement_type,priority,status,publish_time,expire_time,create_by,create_time,update_time) VALUES\n${announcements.map((a)=>`(${a.id},${q(a.title)},${q(a.content)},${q(a.type)},${q(a.priority)},${a.status},${q(a.time)},${a.expire?q(a.expire):'NULL'},1,${q(a.time)},${q(a.time)})`).join(',\n')};`)

lines.push('-- 评论：待审核10条、已驳回6条、已通过10条，内容结合对应新闻。')
lines.push('DELETE FROM news_comment WHERE id BETWEEN 1 AND 40;')
lines.push(`INSERT INTO news_comment (id,news_id,user_id,parent_id,reply_to_user_id,content,audit_status,like_count,reply_count,create_time,update_time) VALUES\n${comments.map((c)=>`(${c[0]},${c[1]},${c[2]},${c[3]===null?'NULL':c[3]},${c[4]===null?'NULL':c[4]},${q(c[5])},${q(c[6])},${c[7]},${c[8]},${q(c[9])},${q(c[9])})`).join(',\n')};`)

lines.push('-- 用户反馈：多类型、多状态、多用户。')
lines.push(`REPLACE INTO user_feedback (id,user_id,feedback_type,title,content,contact,status,reply_content,handled_by,reply_time,create_time,update_time) VALUES\n${feedbacks.map((f)=>`(${f[0]},${f[1]},${q(f[2])},${q(f[3])},${q(f[4])},${q(f[5])},${q(f[6])},${f[7]?q(f[7]):'NULL'},${f[8]===null?'NULL':f[8]},${f[9]?q(f[9]):'NULL'},${q(f[10])},${q(f[9]||f[10])})`).join(',\n')};`)

lines.push('-- 举报记录：覆盖新闻/评论与不同处理状态。')
lines.push(`REPLACE INTO report_record (id,reporter_id,target_type,target_id,reason_type,description,status,handler_id,handle_result,handle_time,create_time,update_time) VALUES\n${reports.map((r)=>`(${r[0]},${r[1]},${q(r[2])},${r[3]},${q(r[4])},${q(r[5])},${q(r[6])},${r[7]===null?'NULL':r[7]},${r[8]?q(r[8]):'NULL'},${r[9]?q(r[9]):'NULL'},${q(r[10])},${q(r[9]||r[10])})`).join(',\n')};`)

lines.push('-- 完整无害敏感词库。')
lines.push('DELETE FROM sensitive_word WHERE id BETWEEN 1 AND 50;')
lines.push(`INSERT INTO sensitive_word (id,word,category,level,replacement,status,create_by,create_time,update_time) VALUES\n${sensitiveWords.map((w)=>`(${w[0]},${q(w[1])},${q(w[2])},${q(w[3])},${q(w[4])},${w[5]},1,${q(w[6])},${q(w[6])})`).join(',\n')};`)

lines.push('-- 导入报告：三批不同文件、新闻主题、链接和失败原因。')
lines.push(importRecords.map(([id,editor,file,total,valid,dup,invalid,imported,time,rows])=>{
  const report={totalRows:total,validCount:valid,duplicateCount:dup,invalidCount:invalid,importedCount:imported,rows}
  return `REPLACE INTO news_import_record (id,editor_id,file_name,total_rows,valid_rows,duplicate_rows,invalid_rows,imported_rows,report_json,create_time) VALUES (${id},${editor},${q(file)},${total},${valid},${dup},${invalid},${imported},${q(JSON.stringify(report))},${q(time)});`
}).join('\n'))

lines.push(`-- 菜单图标字段按语义维护。
UPDATE sys_menu SET menu_icon='EditPen' WHERE id=1;
UPDATE sys_menu SET menu_icon='Checked' WHERE id=2;
UPDATE sys_menu SET menu_icon='Setting' WHERE id=3;
UPDATE sys_menu SET menu_icon='DataLine' WHERE id=4;
UPDATE sys_menu SET menu_icon='HomeFilled' WHERE id=101;
UPDATE sys_menu SET menu_icon='Document' WHERE id=102;
UPDATE sys_menu SET menu_icon='Collection' WHERE id=103;
UPDATE sys_menu SET menu_icon='CircleCheck' WHERE id=201;
UPDATE sys_menu SET menu_icon='Bell' WHERE id=202;
UPDATE sys_menu SET menu_icon='Odometer' WHERE id=301;
UPDATE sys_menu SET menu_icon='User' WHERE id=302;
UPDATE sys_menu SET menu_icon='Connection' WHERE id=303;
UPDATE sys_menu SET menu_icon='PriceTag' WHERE id=304;
UPDATE sys_menu SET menu_icon='Grid' WHERE id=305;
UPDATE sys_menu SET menu_icon='Tickets' WHERE id=306;
UPDATE sys_menu SET menu_icon='Lock' WHERE id=307;
UPDATE sys_menu SET menu_icon='MagicStick' WHERE id=308;
UPDATE sys_menu SET menu_icon='DataAnalysis' WHERE id=401;`)

const rejectedTarget = news.find((n)=>n.status==='rejected')?.id || 40
const pendingTarget = news.find((n)=>n.status==='pending')?.id || 80
lines.push(`-- 通知示例：覆盖五类角色及驳回/通过/提交/系统/关注通知。
REPLACE INTO user_notification (id,user_id,type,title,content,target_type,target_id,is_read,create_time) VALUES
  (9001,2,'REVIEW_REJECTED','稿件被驳回',CONCAT('《', (SELECT title FROM news WHERE id=${rejectedTarget}), '》被驳回，请查看具体审核意见。'),'NEWS',${rejectedTarget},0,'2026-12-24 09:30:00'),
  (9002,2,'REVIEW_APPROVED','稿件审核通过','稿件已通过审核并发布，请查看已发布新闻。','NEWS',82,0,'2026-10-15 09:20:00'),
  (9003,3,'NEWS_SUBMITTED','新稿件待审核','有新的待审稿件需要核对，请进入审核工作台处理。','NEWS',${pendingTarget},0,'2026-12-24 09:50:00'),
  (9004,1,'SYSTEM','系统运行提示','v1.4 试运行期间请关注接口状态、备份记录和操作日志。','NEWS',null,0,'2026-12-24 10:00:00'),
  (9005,4,'FOLLOW_UPDATE','关注事件有新动态','关注的事件关联新闻已更新，请查看引用来源。','NEWS',82,0,'2026-12-24 10:10:00'),
  (9006,5,'SYSTEM','账号安全提示','建议定期查看账号安全等级和登录记录，发现异常及时修改密码。','USER',5,0,'2026-12-24 10:20:00');`)

const output = lines.join('\n\n') + '\n'
fs.writeFileSync(path.join(root, 'sql', 'upgrade-v14-enhance.sql'), output, 'utf8')
console.log(`generated sql/upgrade-v14-enhance.sql (${output.length} chars, ${reviewRows.length} review records)`)

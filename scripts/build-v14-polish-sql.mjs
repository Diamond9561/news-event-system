import fs from 'node:fs'
import path from 'node:path'
import { execFileSync } from 'node:child_process'

const root = process.cwd()
const env = Object.fromEntries(fs.readFileSync(path.join(root, 'deploy', '.env'), 'utf8').split(/\r?\n/)
  .filter((line) => line && !line.startsWith('#') && line.includes('='))
  .map((line) => { const i = line.indexOf('='); return [line.slice(0, i).trim(), line.slice(i + 1).trim()] }))

function queryJson(sql) {
  const out = execFileSync('docker', ['exec', '-e', `MYSQL_PWD=${env.MYSQL_APP_PASSWORD}`, 'news-event-mysql', 'mysql', '-unews_app', '-N', '--raw', '--default-character-set=utf8mb4', 'news_event', '-e', sql], { encoding: 'utf8' })
  return JSON.parse(out.trim())
}

const news = queryJson(`SELECT JSON_ARRAYAGG(JSON_OBJECT(
  'id',id,'title',title,'summary',summary,'content',content,'keyPoints',key_points,'status',status,
  'categoryId',category_id,'eventId',event_id,'createBy',create_by,'coverImage',cover_image,
  'publishTime',DATE_FORMAT(publish_time,'%Y-%m-%d %H:%i:%s'),
  'submitTime',DATE_FORMAT(submit_time,'%Y-%m-%d %H:%i:%s'),
  'createTime',DATE_FORMAT(create_time,'%Y-%m-%d %H:%i:%s'),
  'updateTime',DATE_FORMAT(update_time,'%Y-%m-%d %H:%i:%s'))) FROM news`).sort((a, b) => a.id - b.id)
const events = queryJson(`SELECT JSON_ARRAYAGG(JSON_OBJECT(
  'id',id,'name',event_name,'type',event_type,'region',region,'description',description,'progress',latest_progress,
  'startTime',DATE_FORMAT(start_time,'%Y-%m-%d %H:%i:%s'),'endTime',DATE_FORMAT(end_time,'%Y-%m-%d %H:%i:%s'),'status',status)) FROM event`).sort((a, b) => a.id - b.id)
const participants = queryJson(`SELECT JSON_ARRAYAGG(JSON_OBJECT('eventId',event_id,'type',participant_type,'name',participant_name,'role',role_desc,'stance',stance)) FROM event_participant`)

function q(v) {
  if (v === null || v === undefined) return 'NULL'
  return `'${String(v).replace(/\\/g, '\\\\').replace(/'/g, "''").replace(/\r?\n/g, '\\n')}'`
}
const pad = (n) => String(n).padStart(2, '0')
function toCst(value, fallback = '2026-12-20 09:00:00') {
  const text = value || fallback
  return new Date(String(text).replace(' ', 'T') + '+08:00')
}
function fmt(date) {
  const d = new Date(date.getTime() + 8 * 3600 * 1000)
  return `${d.getUTCFullYear()}-${pad(d.getUTCMonth() + 1)}-${pad(d.getUTCDate())} ${pad(d.getUTCHours())}:${pad(d.getUTCMinutes())}:${pad(d.getUTCSeconds())}`
}
const addHours = (d, h) => new Date(d.getTime() + h * 3600 * 1000)
const shortTitle = (t) => { const s = String(t || '').replace(/[，。！？：:；;“”"'（）()]/g, ''); return s.length > 18 ? `${s.slice(0, 18)}…` : s }

const rejectedTypes = [
  { label: '数据口径', build: (t) => `《${t}》中的关键数据缺少统计时点和样本范围，正文与标题口径也不一致，请核对原始数据后重提。` },
  { label: '信源单一', build: (t) => `关于《${t}》的核心事实目前只依赖单一来源，缺少第二信源交叉印证，请补充权威出处。` },
  { label: '配图不符', build: (t) => `《${t}》的封面画面与主题关联不足，图注也无法对应正文场景，请更换为匹配的配图。` },
  { label: '标题夸大', build: (t) => `标题“${t}”概括过于绝对，正文证据不足以支持该结论，请改为准确、审慎的表述。` },
  { label: '时间错误', build: (t) => `稿件中《${t}》相关事件的发生时间与公开时间线不一致，请核对年月日并同步摘要。` },
  { label: '敏感表述', build: (t) => `《${t}》个别措辞容易引起歧义或不当联想，请改为客观中性表述并补充必要限定。` },
]
const reviewerIds = [3, 6, 7]
const reviewRows = []
let reviewId = 1001
const attemptsByNews = new Map()

function reviewerFor(newsId, attempt) { return reviewerIds[(newsId + attempt * 2) % reviewerIds.length] }
function reasonFor(newsItem, attempt) {
  const type = rejectedTypes[(newsItem.id + attempt + Number(newsItem.categoryId || 1)) % rejectedTypes.length]
  return { type, text: type.build(shortTitle(newsItem.title)) }
}
function addReview(newsId, actorId, action, comment, date) {
  reviewRows.push(`(${reviewId++},${newsId},${actorId},${q(action)},${q(comment)},${q(fmt(date))})`)
}

for (const item of news) {
  const publishAt = item.publishTime ? toCst(item.publishTime) : null
  if (item.status === 'published') {
    const mod = item.id % 20
    const attempts = mod <= 2 ? 0 : mod <= 11 ? 1 : mod <= 17 ? 2 : 3
    attemptsByNews.set(item.id, attempts)
    if (attempts === 0) {
      const submitAt = addHours(publishAt, -(48 + (item.id % 24)))
      const approveAt = new Date(publishAt.getTime() - (12 + item.id % 35) * 60000)
      addReview(item.id, item.createBy || 2, 'submit', `完成《${shortTitle(item.title)}》的采编、数据核对和配图检查，提交审核。`, submitAt)
      const passComments = [
        '标题、摘要、来源与配图交叉核对一致，未发现需要退回的问题，同意发布。',
        '稿件结构完整，关键数据有出处，图片与主题匹配，审核通过。',
        '已核对原文与正文表述，未发现明显偏差，按流程发布。',
      ]
      addReview(item.id, reviewerFor(item.id, 1), 'approve', passComments[item.id % passComments.length], approveAt)
      continue
    }
    const spanDays = 3 + attempts * 2.5 + (item.id % 3)
    const start = addHours(publishAt, -spanDays * 24)
    addReview(item.id, item.createBy || 2, 'submit', `提交《${shortTitle(item.title)}》初稿，附正文、数据来源和配图说明。`, start)
    const spanMs = publishAt.getTime() - start.getTime()
    let lastType = null
    for (let attempt = 1; attempt <= attempts; attempt++) {
      const cycleStart = start.getTime() + spanMs * ((attempt - 1) / attempts)
      const cycleLen = spanMs / attempts
      const rejectAt = new Date(cycleStart + cycleLen * (0.24 + (item.id % 3) * 0.03))
      const resubmitAt = new Date(cycleStart + cycleLen * (0.64 + (attempt % 2) * 0.05))
      const reason = reasonFor(item, attempt)
      lastType = reason.type.label
      addReview(item.id, reviewerFor(item.id, attempt), 'reject', reason.text, rejectAt)
      addReview(item.id, item.createBy || 2, 'resubmit', `已按第 ${attempt} 次意见处理“${reason.type.label}”问题，补充核对说明并重新提交《${shortTitle(item.title)}》。`, resubmitAt)
    }
    const approveAt = new Date(publishAt.getTime() - (8 + item.id % 27) * 60000)
    addReview(item.id, reviewerFor(item.id, attempts), 'approve', `已复核第 ${attempts} 次修改稿，先前“${lastType}”问题已修正，标题、正文和配图一致，同意发布。`, approveAt)
  } else if (item.status === 'offline') {
    const crossedReject = item.id % 3 !== 0
    attemptsByNews.set(item.id, crossedReject ? 1 : 0)
    const start = addHours(publishAt, crossedReject ? -96 : -52)
    addReview(item.id, item.createBy || 2, 'submit', `提交《${shortTitle(item.title)}》审核，附公开信源与配图。`, start)
    if (crossedReject) {
      const reason = reasonFor(item, 1)
      const rejectAt = addHours(start, 20 + item.id % 8)
      const resubmitAt = addHours(rejectAt, 22 + item.id % 10)
      addReview(item.id, reviewerFor(item.id, 1), 'reject', reason.text, rejectAt)
      addReview(item.id, item.createBy || 2, 'resubmit', `已修正“${reason.type.label}”问题并补充来源，重新提交。`, resubmitAt)
    }
    const approveAt = new Date(publishAt.getTime() - (10 + item.id % 20) * 60000)
    addReview(item.id, reviewerFor(item.id, 1), 'approve', crossedReject ? '修改稿已补齐来源和数据说明，同意发布。' : '稿件信息一致，审核通过。', approveAt)
    const offlineAt = addHours(publishAt, 24 + item.id % 60)
    const offlineReasons = [
      `复核发现《${shortTitle(item.title)}》涉及的后续统计数据已更新，先下线并保留历史版本。`,
      `阶段性审查要求核对新口径，稿件《${shortTitle(item.title)}》暂时下线补充说明。`,
      `关联事件信息发生变化，需重新核实《${shortTitle(item.title)}》中的时间与配图。`,
    ]
    addReview(item.id, reviewerFor(item.id, 2), 'offline', offlineReasons[item.id % offlineReasons.length], offlineAt)
  } else if (item.status === 'pending') {
    attemptsByNews.set(item.id, 0)
    const submitAt = toCst(item.submitTime || item.updateTime || item.createTime)
    addReview(item.id, item.createBy || 2, 'submit', `完成《${shortTitle(item.title)}》初稿和资料核对，提交审核。`, submitAt)
    const reviewNotes = [
      '已受理待审稿件，正在核对标题、数据口径和配图来源，尚未形成审核结论。',
      '已进入审核队列，需进一步比对原文发布时间与正文所述事实。',
      '正在核对信源完整性和关键数字，待补充材料后继续处理。',
    ]
    addReview(item.id, reviewerFor(item.id, 1), 'reviewing', reviewNotes[item.id % reviewNotes.length], addHours(submitAt, 4 + item.id % 6))
  } else if (item.status === 'rejected') {
    const attempts = 1 + item.id % 3
    attemptsByNews.set(item.id, attempts)
    const start = toCst(item.createTime)
    addReview(item.id, item.createBy || 2, 'submit', `提交《${shortTitle(item.title)}》初稿审核。`, start)
    let cursor = start
    for (let attempt = 1; attempt <= attempts; attempt++) {
      const reason = reasonFor(item, attempt)
      cursor = addHours(cursor, 8 + (item.id + attempt * 5) % 20)
      addReview(item.id, reviewerFor(item.id, attempt), 'reject', reason.text, cursor)
      if (attempt < attempts) {
        cursor = addHours(cursor, 12 + (item.id + attempt * 3) % 25)
        addReview(item.id, item.createBy || 2, 'resubmit', `已针对“${reason.type.label}”修改并重新提交，请复审。`, cursor)
      }
    }
  } else if (item.status === 'draft') {
    attemptsByNews.set(item.id, 0)
  }
}

const versionRows = []
let versionId = 3001
for (const item of news) {
  const attempts = attemptsByNews.get(item.id) || 0
  const total = item.status === 'published'
    ? (attempts === 0 ? 2 : Math.min(5, attempts + 2))
    : item.status === 'offline' ? 3 : item.status === 'rejected' ? Math.min(4, attempts + 2) : 2
  const paragraphs = String(item.content || item.summary || '').split(/\r?\n\s*\r?\n/).map((p) => p.trim()).filter(Boolean)
  const points = String(item.keyPoints || '').split(/\r?\n+/).map((p) => p.trim()).filter(Boolean)
  const start = toCst(item.createTime || addHours(toCst(item.publishTime || item.updateTime), -72))
  const end = toCst(item.submitTime || item.publishTime || item.updateTime || item.createTime)
  const span = Math.max(3600 * 1000, end.getTime() - start.getTime())
  for (let v = 1; v <= total; v++) {
    const ratio = v / total
    const created = new Date(start.getTime() + span * Math.min(0.96, ratio * 0.95))
    const partCount = Math.max(1, Math.ceil(paragraphs.length * ratio))
    const finalVersion = v === total
    const contentSnapshot = finalVersion ? (item.content || item.summary || '') : paragraphs.slice(0, partCount).join('\n\n')
    const summaryBase = String(item.summary || paragraphs[0] || item.title || '')
    const summaryParts = summaryBase.split(/(?<=[。；！？])/).filter(Boolean)
    const summarySnapshot = finalVersion ? summaryBase : summaryParts.slice(0, Math.max(1, Math.ceil(summaryParts.length * ratio))).join('')
    const pointSnapshot = finalVersion ? (item.keyPoints || '') : points.slice(0, Math.max(1, Math.ceil(points.length * ratio))).join('\n')
    let note
    if (v === 1) note = '首次保存稿件初稿，建立标题、摘要、正文与配图结构'
    else if (finalVersion) note = item.status === 'draft' ? '继续完善初稿正文、数据口径和配图说明' : '完成最终修订，核对标题、数据来源和配图后提交审核'
    else {
      const reason = reasonFor(item, Math.min(v - 1, 3))
      note = `根据第 ${v - 1} 次审核意见修改“${reason.type.label}”相关问题并重新提交`
    }
    const snapshotStatus = finalVersion ? item.status : (v === 1 ? 'draft' : 'pending')
    versionRows.push(`(${versionId++},${item.id},${v},${q(item.title)},${q(summarySnapshot)},${q(pointSnapshot)},${q(contentSnapshot)},${item.categoryId ?? 'NULL'},${q(snapshotStatus)},${q(note)},${item.createBy || 2},${q(fmt(created))})`)
  }
}

const attachments = [
  [82,'中非光伏项目数据说明.txt','text/plain',4280], [82,'社区光伏运维清单.csv','text/csv',3120],
  [70,'中欧班列年度运行摘要.txt','text/plain',5840], [70,'重点口岸班列时刻表.csv','text/csv',4930],
  [64,'湿地保护关键指标表.csv','text/csv',6180], [64,'国家湿地公园名录节选.txt','text/plain',5320],
  [130,'全国算力枢纽布局说明.txt','text/plain',7020], [130,'八大枢纽算力统计.csv','text/csv',3890],
  [49,'全国算力网扩容数据表.csv','text/csv',4670], [36,'农村人居环境整治指标.txt','text/plain',3460],
  [20,'中国空间站在轨项目摘要.txt','text/plain',6210], [42,'过境免签政策要点.txt','text/plain',3840],
  [128,'智能工厂梯度培育名单节选.csv','text/csv',7420], [104,'体育消费券带动效应统计.csv','text/csv',2950],
  [86,'新能源汽车产销数据说明.txt','text/plain',5580], [87,'县域商业行动进展摘要.txt','text/plain',4020],
  [73,'基层立法联系点案例汇编.txt','text/plain',4890], [81,'2035年减排目标说明.txt','text/plain',4360],
]

const eventParticipantMap = new Map()
for (const p of participants || []) {
  if (!eventParticipantMap.has(p.eventId)) eventParticipantMap.set(p.eventId, [])
  eventParticipantMap.get(p.eventId).push(p)
}
const eventNarratives = {
  1: { context: '红海航道安全、苏伊士运河收入与亚欧供应链成本相互牵动，航线选择已从运输议题扩展为保险、能源和港口调度问题。', stakeholders: '埃及苏伊士运河管理局关注通行量与财政收入，马士基等航运企业侧重船员与船舶安全，保险机构重新评估战争险费率，联合国安理会则推动停止袭击商船。', next: '下一步应观察也门周边安全态势、战争险报价以及船公司复航评估，运河收入能否回升取决于商业航运是否恢复稳定预期。' },
  2: { context: '芯片制造补贴、出口管制和设备交付周期叠加，主要经济体把本土产能、邻近地区配套与供应链韧性放在同一政策框架内。', stakeholders: '美国、欧盟、日本和印度政府侧重产业补贴与制造回流，台积电、三星、英特尔等企业权衡扩产成本，设备材料供应商和下游电子企业关注产能释放节奏。', next: '后续看点是新厂投产良率、先进设备交付以及关键材料库存，补贴能否转化为稳定产能仍取决于人才、订单和跨区域配套。' },
  3: { context: '欧洲能源转型同时面对可再生能源扩张、电网老旧、审批周期和冬季保供压力，政策目标与项目落地速度之间存在明显落差。', stakeholders: '欧盟委员会推动减排与电网互联，各成员国能源部门协调审批，输电运营商承担并网改造，工业企业与居民则关注电价和供应稳定性。', next: '需要继续关注电网扩容审批、储能项目投运和冬季电价波动，跨境互联线路能否按期并网将直接影响新能源消纳。' },
  4: { context: '中国航天从空间站常态化运营延伸到探月、深空探测和卫星应用，任务规模扩大后，科研产出、在轨安全与工程节奏需要同步平衡。', stakeholders: '国家航天局和载人航天工程办公室负责任务统筹，航天员与科研团队开展在轨实验，运载火箭和飞船研制单位保障轮换与应急返回，国际合作机构关注数据共享。', next: '后续看点包括空间站实验项目滚动实施、神舟飞船轮换安排以及深空探测任务节点，公众也会关注科研成果转化和商业航天协同。' },
  5: { context: '全球高温、强降雨、干旱和热带气旋交替出现，极端天气对粮食、电力、交通、保险和公共卫生形成连锁影响。', stakeholders: '世界气象组织和各国气象部门负责监测预警，应急与水利部门组织防灾，农业和保险行业评估损失，地方政府与社区需要把预警转化为人员转移和基础设施防护。', next: '下一步应关注季节预测更新、主要粮食产区旱涝变化以及气候适应资金落实，早期预警能否覆盖脆弱社区是减灾成效的关键。' },
  6: { context: '乡村振兴从基础设施补短板转向产业、人才、公共服务和生态治理协同，数字技术开始进入快递、植保和基层服务场景。', stakeholders: '农业农村部门统筹行动方案，县级和乡镇政府推动项目落地，村集体、合作社与农户参与特色产业，电商和物流企业补足流通网络。', next: '后续应观察农村人居环境长效管护、县域产业收益分配和数字基础设施使用率，农民持续增收仍是检验建设成效的核心。' },
  7: { context: '高水平对外开放从关税减让延伸到制度型开放，自贸试验区、自由贸易港和区域贸易安排共同影响外资预期与跨境服务便利度。', stakeholders: '商务主管部门推进规则对接，海关和口岸单位优化通关，外资企业关注准入与政策稳定性，外贸企业和跨境服务提供者侧重签证、支付与物流便利。', next: '需要关注自贸试验区新规落地、跨境服务负面清单以及重大展会订单转化，制度型开放能否降低合规成本将影响外资长期布局。' },
  8: { context: '人工智能、算力基础设施和机器人应用同步扩张，技术突破与治理规则需要并行，产业机会和算力能耗成为同一议题的两面。', stakeholders: '工业和信息化部门推动产业融合，国家数据局统筹算力与数据要素，科研机构攻关模型和算力技术，平台企业与制造企业寻找可落地的行业场景。', next: '后续看点在于智能算力利用率、行业模型的实际收益以及生成内容标识执行情况，治理规则能否跟上应用扩散会影响市场信心。' },
  9: { context: '民生保障从扩大服务供给转向提高可及性和均衡性，就业、养老、托育、医疗和社区服务需要与基层治理能力同步提升。', stakeholders: '人社、民政、医保和卫健部门分别承担就业、养老、救助与医疗服务职责，街道社区负责需求摸排，社会组织、企业和居民共同参与服务供给。', next: '下一步关注完整社区试点扩面、养老托育设施运营和医保异地结算体验，基层人员与经费保障决定服务能否长期稳定。' },
  10: { context: '生态文明建设进入降碳、减污、扩绿、增长协同推进阶段，能源结构、产业转型和生态修复需要在同一空间布局中协调。', stakeholders: '生态环境和林业草原部门负责监管修复，能源企业推进风光储项目，地方政府统筹产业与用地，科研机构监测生物多样性和碳汇变化，社区居民参与日常管护。', next: '后续应关注湿地与珊瑚礁修复成效、新能源消纳和绿色项目融资，生态指标能否稳定改善取决于长期管护和跨部门协同。' },
  11: { context: '元首外交与多边协调围绕全球发展、安全和治理议题展开，高层交往为双边合作和多边机制提供政治引领。', stakeholders: '中国外交部门推进高层交往和多边议程，共建国家关注发展融资与项目落地，联合国等国际组织关注全球倡议机制化，企业和民间机构侧重经贸与人文交流。', next: '下一步应观察全球治理之友小组扩员、重大多双边会议成果和合作项目落实，倡议能否形成持续机制是外部关注重点。' },
  12: { context: '全过程人民民主与法治建设把基层协商、立法联系点、政务公开和行政执法规范连接起来，制度运行效果最终体现在群众可感的公共事务中。', stakeholders: '全国人大及其常委会推进立法与联系点建设，司法行政机关提供公共法律服务，地方政府规范涉企执法，基层群众和中小学生通过意见征集渠道参与立法建议。', next: '后续看点是基层立法联系点扩面后的意见采纳质量、涉企执法问题整改以及公共法律服务可及性，制度成效需要持续评估。' },
  13: { context: '中国特色大国外交以周边和区域合作为重要方向，互联互通、贸易投资和人文交流共同构成关系的稳定基础。', stakeholders: '外交和商务部门推进条约与经贸议程，中亚和东盟国家政府关注通道、市场与投资，铁路港口企业承担项目运营，留学生和旅游从业者受益于人员往来便利化。', next: '下一步需关注合作条约落实、跨境铁路和口岸效率以及贸易结构变化，项目收益和人员往来便利度将检验区域合作韧性。' },
  14: { context: '全球气候治理从减排目标转向资金、适应能力和技术合作，极端天气影响上升使发展中国家对公平转型的诉求更加突出。', stakeholders: '联合国气候机制组织多边谈判，中国和欧盟推动绿色合作，发展中国家关注适应资金和技术转移，光伏、储能企业与金融机构参与项目投融资。', next: '后续应观察新一轮气候承诺、适应资金到位和绿色技术合作项目，目标能否转化为可核查的减排与韧性建设是核心看点。' },
  15: { context: '中国经济高质量发展把扩大内需、产业升级、区域协调和新质生产力培育结合起来，政策效果体现在投资结构、消费活力和企业预期上。', stakeholders: '宏观管理部门统筹财政货币政策，地方政府推动重大项目和产业协作，制造业与服务业企业调整投资，居民部门关注就业、收入和消费环境。', next: '下一步看点是设备更新和消费品以旧换新落地、民间投资恢复以及重点区域产业协同，政策传导到企业订单和居民收入才会形成稳定动能。' },
  16: { context: '文化传承与文旅融合把非遗保护、公共文化服务和消费场景连接起来，传统文化资源需要通过数字化和日常体验获得新的传播方式。', stakeholders: '文化和旅游部门统筹保护利用，非遗传承人维护技艺，博物馆和景区开发体验项目，文旅企业负责运营，年轻游客通过短视频和线下活动参与传播。', next: '后续关注非遗项目活化后的持续运营、公共文化空间利用率和文旅消费品质，避免同质化开发需要内容与服务同步提升。' },
  17: { context: '文化遗产保护从抢救性修缮转向系统保护、考古研究和公共传播，考古发现需要与博物馆展陈和公众教育形成闭环。', stakeholders: '文物和考古部门负责调查保护，高校与科研院所开展多学科研究，博物馆承担展陈教育，地方政府协调建设控制，社会力量和志愿者参与监督传播。', next: '下一步应关注重点遗址保护规划、考古成果发布和博物馆公共教育，保护范围与城乡建设之间的协调仍是长期任务。' },
  18: { context: '体育强国建设把竞技备战、群众体育、体教融合和体育产业放在同一发展框架中，优势项目与基层人才培养需要顺畅衔接。', stakeholders: '体育总局和单项协会负责竞赛与备战，省市队和学校培养后备人才，场馆运营单位提升开放效率，运动员、教练员和体育企业共同构成产业生态。', next: '后续看点是重大赛事备战、全运会人才输送和场馆赛后利用，青少年训练质量与基层教练供给决定优势项目能否持续。' },
  19: { context: '全民健身与体育产业从场地建设转向赛事供给、健身指导和服务消费，社区设施能否被持续使用比单纯增加数量更重要。', stakeholders: '体育和住建部门推动设施进社区公园，单项协会组织群众赛事，场馆与培训机构提供指导，居民和户外运动社群形成稳定参与人群，地方文旅部门联动消费场景。', next: '下一步关注社区器材维护、群众赛事安全和体育消费场景创新，场地开放时间与指导服务会直接影响全民健身参与度。' },
  20: { context: '绿色低碳转型涉及能源、产业、交通和生态多个系统，新能源装机扩张需要与电网消纳、储能和传统产业改造同步。', stakeholders: '能源和生态环境部门制定转型政策，电网与发电企业协调消纳，制造企业推进节能改造，盐湖锂、光伏和储能企业拓展绿色产业链，居民感受来自交通与用能变化。', next: '后续应关注新能源利用率、关键矿产开发与生态保护边界以及绿色金融成本，转型节奏需要兼顾供电安全和产业竞争力。' },
  21: { context: '加沙人道主义救援受通行口岸、安全环境和资金缺口共同制约，医疗、饮水、食品与冬季安置物资都依赖稳定运输和分发体系。', stakeholders: '联合国人道机构负责协调救援，以色列和巴勒斯坦相关方面影响过境与通行，埃及和卡塔尔参与斡旋，国际非政府组织承担医疗与物资分发，捐助国决定资金到位速度。', next: '下一步观察过境点开放数量、凯雷姆沙洛姆卡车通行量和冬季物资到位率，持续安全通道与燃料供应决定医疗和安置服务能否恢复。' },
  22: { context: '教育、科技、人才一体化改革把学科设置、产教融合和重大工程人才需求联系起来，低空经济等新产业正在倒逼专业调整。', stakeholders: '教育部门调整专业目录，高校和职业院校重组课程，科研院所与重大工程单位提供实践平台，无人机、船舶和高端装备企业参与订单式培养，青年人才关注职业通道。', next: '后续应观察新增专业招生质量、企业实训岗位和重大工程人才留存，产教融合能否形成稳定培养链是关键。' },
  23: { context: '区域协调发展依托城市群、交通网络和产业协作优化空间布局，基础设施联通之后，公共服务和产业分工需要进一步深化。', stakeholders: '国家发展改革部门统筹区域战略，京津冀等地方政府推进交通与产业协作，铁路和港口企业承担互联互通，制造与外贸企业选择布局，居民关注就业和公共服务共享。', next: '下一步看点是城际铁路运营效率、跨区域产业协作项目和基本公共服务共享，通道优势能否转化为产业和人才集聚仍需观察。' },
  24: { context: '健康中国建设把基层医疗、公共卫生、中医药和数字健康融合起来，优质资源下沉需要解决人才、设备和医保结算的衔接。', stakeholders: '卫健和医保部门推进医共体与支付改革，县级医院带动乡镇卫生院，家庭医生团队服务重点人群，中医药机构和医药企业丰富供给，居民关注就医距离、费用和慢病管理。', next: '后续应关注紧密型县域医共体运行、家庭医生签约服务质量以及基层药品和设备保障，居民实际就医负担是检验成效的直接指标。' },
  25: { context: '数字经济与实体经济融合从基础设施铺设转向算力调度、智能工厂和数据要素流通，绿色电力与算力布局开始协同规划。', stakeholders: '国家数据局和能源局统筹算力、数据与电力，电信运营商建设网络，互联网和人工智能企业提供模型服务，制造企业推进智能工厂改造，地方园区承担项目落地。', next: '下一步看点是八大枢纽算力利用率、智能工厂改造收益和数据流通规则，算力成本与绿电供给将决定融合应用能否规模化。' },
}
const eventSqlRows = []
for (const event of events) {
  const related = news.filter((n) => n.eventId === event.id && n.status === 'published')
    .sort((a, b) => String(b.publishTime || '').localeCompare(String(a.publishTime || '')))
  const ps = eventParticipantMap.get(event.id) || []
  const oldDesc = String(event.description || '').trim().replace(/[。.]$/, '')
  const oldProgress = String(event.progress || '').trim()
  const narrative = eventNarratives[event.id]
  if (narrative) {
    const firstRelated = related[0]
      ? '发展脉络方面，' + String(related[0].publishTime || '').slice(0, 10) + ' 的公开报道《' + related[0].title + '》给出最新事实：' + (related[0].summary || shortTitle(related[0].title))
      : '围绕“' + event.name + '”，系统持续汇集权威信源和公开数据，按时间顺序记录关键节点与政策变化。'
    const secondRelated = related[1]
      ? '进一步看，' + String(related[1].publishTime || '').slice(0, 10) + ' 的关联报道《' + related[1].title + '》补充了另一侧信息：' + (related[1].summary || shortTitle(related[1].title))
      : '相关报道同时关注事件对产业链、公共服务和区域协同的影响，避免只看单一节点。'
    const participantNote = ps.length ? ' 已纳入系统跟踪的主体包括' + ps.map((p) => p.name).join('、') + '。' : ''
    const customBg = [oldDesc + '。' + narrative.context, firstRelated, secondRelated, narrative.stakeholders + participantNote].join('\n\n')
    const recentLead = event.id % 2 === 0 ? '最新节点显示' : '最近一次公开更新中'
    const recentNode = related[0]
      ? recentLead + '，' + String(related[0].publishTime || '').slice(0, 10) + '，《' + related[0].title + '》披露：' + (related[0].summary || '')
      : '当前状态仍以已公开信息为准，系统继续汇总权威信源发布的新数据和新表态。'
    const customProgress = [oldProgress || '事件目前处于跟踪阶段，相关报道和主体表态持续更新。', recentNode, narrative.next].join('\n\n')
    eventSqlRows.push('UPDATE event SET description=' + q(customBg) + ', latest_progress=' + q(customProgress) + ' WHERE id=' + event.id + ';')
    continue
  }
  const bg = [
    `${oldDesc}。该事件自 ${String(event.startTime || '').slice(0, 10)} 起进入系统跟踪范围，区域涉及${event.region || '全球'}，类型归入${event.type || '综合'}。`,
    related[0] ? `发展脉络方面，${String(related[0].publishTime || '').slice(0, 10)} 的公开报道《${related[0].title}》给出最新事实：${related[0].summary || shortTitle(related[0].title)}` : `围绕“${event.name}”，系统持续汇集权威信源和公开数据，按时间顺序记录关键节点与政策变化。`,
    related[1] ? `进一步看，${String(related[1].publishTime || '').slice(0, 10)} 的关联报道《${related[1].title}》补充了另一侧信息：${related[1].summary || shortTitle(related[1].title)}` : `相关报道同时关注事件对产业链、公共服务和区域协同的影响，避免只看单一节点。`,
    ps.length ? `涉及主体包括${ps.map((p) => `${p.name}（${p.role || (p.type === 'country' ? '国家主体' : p.type === 'org' ? '机构' : '相关人物')}）`).join('、')}。各方立场主要表现为：${ps.map((p) => p.stance || '主张依据公开信息持续沟通').join('；')}。` : `事件涉及政府部门、行业机构、研究单位和直接利益相关方，各方均强调以公开数据和权威发布为依据推进后续工作。`,
  ].join('\n\n')
  const progress = [
    oldProgress || `事件目前处于跟踪阶段，相关报道和主体表态持续更新。`,
    related[0] ? `最近节点：${String(related[0].publishTime || '').slice(0, 10)}，${related[0].title}。${related[0].summary || ''}` : `最近节点：系统继续汇总权威信源发布的新数据和新表态。`,
    related[1] ? `补充进展：${related[1].title}。${related[1].summary || ''}` : `当前状态与下一步看点将依据后续权威发布持续更新。`,
  ].join('\n\n')
  eventSqlRows.push(`UPDATE event SET description=${q(bg)}, latest_progress=${q(progress)} WHERE id=${event.id};`)
}

const lines = []
lines.push('-- ============================================================')
lines.push('-- v1.4.5 细节完善数据（可重复执行）')
lines.push('-- 审核链多样化、审核员补充、新闻版本、附件和事件长文本。')
lines.push('-- 执行顺序：seed.sql -> upgrade-v14-polish.sql')
lines.push('-- ============================================================')
lines.push('SET NAMES utf8mb4;\nUSE news_event;')
lines.push(`-- 增加两名审核编辑，用于形成不同审核人和审核意见。
REPLACE INTO sys_user (id,username,password,real_name,avatar,department,contact,bio,password_update_time,password_strength,role_id,status,create_time,update_time) VALUES
(6,'reviewer2','e10adc3949ba59abbe56e057f20f883e','审核编辑·李雯','/images/avatar-default.svg','审核编辑部 / 经济与国际稿件','reviewer2@news-event.local','负责经济、国际类稿件复审。','2026-09-18 10:20:00','weak',3,1,'2026-09-01 09:00:00','2026-09-18 10:20:00'),
(7,'reviewer3','e10adc3949ba59abbe56e057f20f883e','审核编辑·周宁','/images/avatar-default.svg','审核编辑部 / 科技与社会稿件','reviewer3@news-event.local','负责科技、社会类稿件复审。','2026-10-08 15:40:00','weak',3,1,'2026-09-01 09:00:00','2026-10-08 15:40:00');`)
lines.push('-- 审核记录：混合一次通过、一次/两次/三次驳回后通过、长期待审、最终驳回和发布后下线。')
lines.push('DELETE FROM review_record WHERE id BETWEEN 1000 AND 3999;')
lines.push(`INSERT INTO review_record (id,news_id,reviewer_id,action,comment,create_time) VALUES\n${reviewRows.join(',\n')};`)
lines.push('-- 新闻版本：每次审核修改形成对应版本快照，全部新闻至少 2 个版本。')
lines.push('DELETE FROM news_version WHERE id BETWEEN 1 AND 9999;')
lines.push(`INSERT INTO news_version (id,news_id,version_no,title,summary,key_points,content,category_id,status,change_note,editor_id,create_time) VALUES\n${versionRows.join(',\n')};`)
lines.push('-- 新闻附件：覆盖重点报道，支持下载与预览占位。')
lines.push('DELETE FROM news_attachment WHERE id BETWEEN 1 AND 60;')
lines.push(`INSERT INTO news_attachment (id,news_id,file_name,file_url,file_type,file_size,uploader_id,create_time) VALUES\n${attachments.map((a, i) => `(${i + 1},${a[0]},${q(a[1])},${q(`/api/v14/attachments/${i + 1}/download`)},${q(a[2])},${a[3]},2,${q(fmt(new Date(new Date('2026-12-18T09:00:00+08:00').getTime() + i * 3600 * 1000)))})`).join(',\n')};`)
lines.push('-- 25 个事件背景与最新进展扩充为多段内容。')
lines.push(eventSqlRows.join('\n'))

const output = lines.join('\n\n') + '\n'
fs.writeFileSync(path.join(root, 'sql', 'upgrade-v14-polish.sql'), output, 'utf8')
console.log(`generated sql/upgrade-v14-polish.sql (${output.length} chars, ${reviewRows.length} reviews, ${versionRows.length} versions, ${attachments.length} attachments, ${events.length} events)`)

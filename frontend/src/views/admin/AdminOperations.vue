<template>
  <div class="ops-page" v-loading="loading">
    <div class="page-intro">
      <div><h2>内容与系统运营</h2><p>统一处理评论、举报、公告、轮播、字典、敏感词、反馈和备份记录；所有操作受角色权限表约束。</p></div>
      <div class="intro-badges"><span>角色：{{ userStore.roleCode }}</span><span>v1.4 运营中心</span></div>
    </div>

    <el-tabs v-model="activeTab" class="ops-tabs" @tab-change="loadActive">
      <el-tab-pane label="评论审核" name="comments">
        <div class="tab-toolbar"><el-radio-group v-model="commentStatus" size="small" @change="loadComments"><el-radio-button value="pending">待审核</el-radio-button><el-radio-button value="approved">已通过</el-radio-button><el-radio-button value="rejected">已驳回</el-radio-button><el-radio-button value="">全部</el-radio-button></el-radio-group><el-button size="small" @click="loadComments">刷新</el-button></div>
        <el-table :data="comments" border stripe>
          <el-table-column prop="id" label="ID" width="65" /><el-table-column prop="userName" label="用户" width="100" /><el-table-column prop="newsTitle" label="新闻" min-width="200" show-overflow-tooltip /><el-table-column prop="content" label="评论内容" min-width="280" show-overflow-tooltip /><el-table-column label="状态" width="90"><template #default="{row}"><el-tag size="small" :type="statusTag(row.auditStatus)">{{ statusText(row.auditStatus) }}</el-tag></template></el-table-column><el-table-column label="时间" width="145"><template #default="{row}">{{ fmt(row.createTime) }}</template></el-table-column><el-table-column label="操作" width="150" fixed="right"><template #default="{row}"><el-button size="small" type="success" link :disabled="row.auditStatus==='approved'" @click="applyCommentAudit(row,'approved')">通过</el-button><el-button size="small" type="danger" link :disabled="row.auditStatus==='rejected'" @click="applyCommentAudit(row,'rejected')">驳回</el-button></template></el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="举报处理" name="reports">
        <div class="tab-toolbar"><el-button size="small" @click="loadReports">刷新</el-button></div>
        <el-table :data="reports" border stripe>
          <el-table-column prop="id" label="ID" width="65" /><el-table-column prop="targetType" label="对象" width="90" /><el-table-column prop="targetId" label="对象ID" width="80" /><el-table-column prop="reasonType" label="类型" width="100" /><el-table-column prop="description" label="举报说明" min-width="250" show-overflow-tooltip /><el-table-column label="状态" width="95"><template #default="{row}"><el-tag size="small" :type="reportTag(row.status)">{{ reportStatus(row.status) }}</el-tag></template></el-table-column><el-table-column label="操作" width="130" fixed="right"><template #default="{row}"><el-button size="small" type="primary" plain :disabled="['resolved','rejected'].includes(row.status)" @click="openReport(row)">处理</el-button></template></el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane v-if="canAdmin" label="系统公告" name="announcements">
        <div class="tab-toolbar"><el-button type="primary" size="small" @click="openAnnouncement()">发布公告</el-button></div>
        <el-table :data="announcements" border stripe><el-table-column prop="id" label="ID" width="65" /><el-table-column prop="title" label="标题" min-width="230" /><el-table-column prop="announcementType" label="类型" width="120" /><el-table-column prop="priority" label="优先级" width="90" /><el-table-column label="状态" width="85"><template #default="{row}"><el-tag size="small" :type="row.status===1?'success':'info'">{{ row.status===1?'发布中':'已下线' }}</el-tag></template></el-table-column><el-table-column label="发布时间" width="145"><template #default="{row}">{{ fmt(row.publishTime) }}</template></el-table-column><el-table-column label="操作" width="150"><template #default="{row}"><el-button link type="primary" size="small" @click="openAnnouncement(row)">编辑</el-button><el-button link type="danger" size="small" @click="removeAnnouncement(row.id)">删除</el-button></template></el-table-column></el-table>
      </el-tab-pane>

      <el-tab-pane v-if="canAdmin" label="首页轮播" name="banners">
        <div class="tab-toolbar"><el-button type="primary" size="small" @click="openBanner()">新增轮播</el-button></div>
        <el-table :data="banners" border stripe><el-table-column prop="id" label="ID" width="65" /><el-table-column label="图片" width="115"><template #default="{row}"><img :src="row.imageUrl" class="banner-thumb" /></template></el-table-column><el-table-column prop="title" label="标题" min-width="240" show-overflow-tooltip /><el-table-column prop="sourceName" label="来源" width="140" /><el-table-column prop="sortOrder" label="排序" width="70" /><el-table-column label="状态" width="85"><template #default="{row}"><el-tag size="small" :type="row.status===1?'success':'info'">{{ row.status===1?'上线':'下线' }}</el-tag></template></el-table-column><el-table-column label="操作" width="150"><template #default="{row}"><el-button link type="primary" size="small" @click="openBanner(row)">编辑</el-button><el-button link type="danger" size="small" @click="removeBanner(row.id)">删除</el-button></template></el-table-column></el-table>
      </el-tab-pane>

      <el-tab-pane label="敏感词" name="sensitive">
        <div class="tab-toolbar"><el-button type="primary" size="small" @click="openWord()">新增词条</el-button><span class="hint">评论与稿件提交时自动校验；当前种子均为无害示例词。</span></div>
        <el-table :data="words" border stripe><el-table-column prop="id" label="ID" width="65" /><el-table-column prop="word" label="词条" width="180" /><el-table-column prop="category" label="分类" width="120" /><el-table-column prop="level" label="级别" width="100" /><el-table-column prop="replacement" label="替换建议" min-width="180" /><el-table-column label="状态" width="85"><template #default="{row}"><el-tag size="small" :type="row.status===1?'danger':'info'">{{ row.status===1?'启用':'停用' }}</el-tag></template></el-table-column><el-table-column label="操作" width="150"><template #default="{row}"><el-button link type="primary" size="small" @click="openWord(row)">编辑</el-button><el-button link type="danger" size="small" @click="removeWord(row.id)">删除</el-button></template></el-table-column></el-table>
      </el-tab-pane>

      <el-tab-pane v-if="canAdmin" label="数据字典" name="dicts">
        <div class="tab-toolbar"><el-button type="primary" size="small" @click="openDict()">新增字典</el-button></div>
        <el-table :data="dicts" border stripe max-height="560"><el-table-column prop="dictType" label="字典类型" width="170" /><el-table-column prop="dictLabel" label="显示名称" width="150" /><el-table-column prop="dictValue" label="值" width="150" /><el-table-column prop="sortOrder" label="排序" width="70" /><el-table-column label="状态" width="85"><template #default="{row}"><el-tag size="small" :type="row.status===1?'success':'info'">{{ row.status===1?'启用':'停用' }}</el-tag></template></el-table-column><el-table-column prop="remark" label="备注" min-width="180" /><el-table-column label="操作" width="150"><template #default="{row}"><el-button link type="primary" size="small" @click="openDict(row)">编辑</el-button><el-button link type="danger" size="small" @click="removeDict(row.id)">删除</el-button></template></el-table-column></el-table>
      </el-tab-pane>

      <el-tab-pane v-if="canAdmin" label="用户反馈" name="feedback">
        <div class="tab-toolbar"><el-button size="small" @click="loadFeedback">刷新</el-button></div>
        <el-table :data="feedbackList" border stripe><el-table-column prop="id" label="ID" width="65" /><el-table-column prop="feedbackType" label="类型" width="110" /><el-table-column prop="title" label="标题" min-width="210" /><el-table-column prop="content" label="内容" min-width="260" show-overflow-tooltip /><el-table-column label="状态" width="95"><template #default="{row}"><el-tag size="small" :type="feedbackTag(row.status)">{{ feedbackStatus(row.status) }}</el-tag></template></el-table-column><el-table-column label="操作" width="120"><template #default="{row}"><el-button size="small" type="primary" plain @click="openReply(row)">回复</el-button></template></el-table-column></el-table>
      </el-tab-pane>

      <el-tab-pane v-if="canAdmin" label="数据备份" name="backups">
        <div class="tab-toolbar"><el-button type="primary" size="small" :loading="backupLoading" @click="runBackup">立即生成逻辑备份</el-button><span class="hint">备份完成后自动写入操作日志。</span></div>
        <el-table :data="backups" border stripe><el-table-column prop="id" label="ID" width="65" /><el-table-column prop="backupName" label="备份文件" min-width="260" /><el-table-column label="大小" width="110"><template #default="{row}">{{ fileSize(row.fileSize) }}</template></el-table-column><el-table-column label="状态" width="90"><template #default="{row}"><el-tag size="small" :type="row.status==='success'?'success':'danger'">{{ row.status==='success'?'成功':'失败' }}</el-tag></template></el-table-column><el-table-column prop="operationLogId" label="关联日志" width="95" /><el-table-column label="时间" width="155"><template #default="{row}">{{ fmt(row.createTime) }}</template></el-table-column><el-table-column prop="remark" label="备注" min-width="190" /></el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="reportVisible" title="处理举报" width="500px"><el-form label-width="88px"><el-form-item label="处理状态"><el-select v-model="reportForm.status" style="width:100%"><el-option label="已处理" value="resolved" /><el-option label="不受理" value="rejected" /><el-option label="处理中" value="processing" /></el-select></el-form-item><el-form-item label="处理结果"><el-input v-model="reportForm.handleResult" type="textarea" :rows="4" placeholder="结果将通知举报人" /></el-form-item></el-form><template #footer><el-button @click="reportVisible=false">取消</el-button><el-button type="primary" @click="submitReportHandle">确认处理</el-button></template></el-dialog>

    <el-dialog v-model="announcementVisible" :title="announcementForm.id?'编辑公告':'发布公告'" width="600px"><el-form label-width="95px"><el-form-item label="标题"><el-input v-model="announcementForm.title" /></el-form-item><el-form-item label="类型"><el-select v-model="announcementForm.announcementType" style="width:180px"><el-option v-for="item in typeDicts" :key="item.id" :label="item.dictLabel" :value="item.dictValue" /></el-select></el-form-item><el-form-item label="优先级"><el-radio-group v-model="announcementForm.priority"><el-radio-button value="normal">普通</el-radio-button><el-radio-button value="high">重要</el-radio-button><el-radio-button value="urgent">紧急</el-radio-button></el-radio-group></el-form-item><el-form-item label="公告正文"><el-input v-model="announcementForm.content" type="textarea" :rows="6" /></el-form-item><el-form-item label="状态"><el-switch v-model="announcementForm.status" :active-value="1" :inactive-value="0" active-text="发布" /></el-form-item></el-form><template #footer><el-button @click="announcementVisible=false">取消</el-button><el-button type="primary" @click="saveAnnouncementForm">保存</el-button></template></el-dialog>

    <el-dialog v-model="bannerVisible" :title="bannerForm.id?'编辑轮播':'新增轮播'" width="590px"><el-form label-width="95px"><el-form-item label="关联新闻ID"><el-input-number v-model="bannerForm.newsId" :min="1" controls-position="right" /></el-form-item><el-form-item label="标题"><el-input v-model="bannerForm.title" /></el-form-item><el-form-item label="副标题"><el-input v-model="bannerForm.subtitle" type="textarea" :rows="2" /></el-form-item><el-form-item label="图片地址"><el-input v-model="bannerForm.imageUrl" placeholder="/images/demo/news-097.webp" /></el-form-item><el-form-item label="来源"><el-input v-model="bannerForm.sourceName" /></el-form-item><el-form-item label="排序"><el-input-number v-model="bannerForm.sortOrder" :min="1" /></el-form-item><el-form-item label="上线"><el-switch v-model="bannerForm.status" :active-value="1" :inactive-value="0" /></el-form-item></el-form><template #footer><el-button @click="bannerVisible=false">取消</el-button><el-button type="primary" @click="saveBannerForm">保存</el-button></template></el-dialog>

    <el-dialog v-model="wordVisible" :title="wordForm.id?'编辑敏感词':'新增敏感词'" width="500px"><el-form label-width="88px"><el-form-item label="词条"><el-input v-model="wordForm.word" /></el-form-item><el-form-item label="分类"><el-input v-model="wordForm.category" /></el-form-item><el-form-item label="级别"><el-select v-model="wordForm.level" style="width:100%"><el-option label="低" value="low" /><el-option label="中" value="medium" /><el-option label="高" value="high" /></el-select></el-form-item><el-form-item label="替换建议"><el-input v-model="wordForm.replacement" /></el-form-item><el-form-item label="启用"><el-switch v-model="wordForm.status" :active-value="1" :inactive-value="0" /></el-form-item></el-form><template #footer><el-button @click="wordVisible=false">取消</el-button><el-button type="primary" @click="saveWordForm">保存</el-button></template></el-dialog>

    <el-dialog v-model="dictVisible" :title="dictForm.id?'编辑字典':'新增字典'" width="520px"><el-form label-width="95px"><el-form-item label="字典类型"><el-input v-model="dictForm.dictType" /></el-form-item><el-form-item label="显示名称"><el-input v-model="dictForm.dictLabel" /></el-form-item><el-form-item label="字典值"><el-input v-model="dictForm.dictValue" /></el-form-item><el-form-item label="主题色"><el-input v-model="dictForm.themeColor" placeholder="#2563eb" /></el-form-item><el-form-item label="排序"><el-input-number v-model="dictForm.sortOrder" :min="0" /></el-form-item><el-form-item label="启用"><el-switch v-model="dictForm.status" :active-value="1" :inactive-value="0" /></el-form-item></el-form><template #footer><el-button @click="dictVisible=false">取消</el-button><el-button type="primary" @click="saveDictForm">保存</el-button></template></el-dialog>

    <el-dialog v-model="feedbackVisible" title="回复用户反馈" width="500px"><el-form label-width="88px"><el-form-item label="反馈标题"><el-input :model-value="feedbackTarget?.title" disabled /></el-form-item><el-form-item label="回复内容"><el-input v-model="replyForm.replyContent" type="textarea" :rows="4" /></el-form-item><el-form-item label="状态"><el-select v-model="replyForm.status" style="width:100%"><el-option label="已回复" value="replied" /><el-option label="处理中" value="processing" /><el-option label="已关闭" value="closed" /></el-select></el-form-item></el-form><template #footer><el-button @click="feedbackVisible=false">取消</el-button><el-button type="primary" @click="submitReply">发送回复</el-button></template></el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import {
  auditComment as auditCommentApi, deleteAnnouncement, deleteBanner, deleteDict, deleteSensitiveWord,
  getDicts, getManageAnnouncements, getManageBanners, getManageComments, getManageDicts,
  getManageFeedback, getManageReports, getSensitiveWords, getBackups, handleReport,
  replyFeedback, saveAnnouncement, saveBanner, saveDict, saveSensitiveWord, triggerBackup,
} from '@/api/v14'

const userStore = useUserStore()
const canAdmin = computed(() => userStore.roleCode === 'ADMIN')
const activeTab = ref('comments')
const loading = ref(false)
const commentStatus = ref('pending')
const comments = ref([]); const reports = ref([]); const announcements = ref([]); const banners = ref([])
const words = ref([]); const dicts = ref([]); const feedbackList = ref([]); const backups = ref([]); const typeDicts = ref([])
const backupLoading = ref(false)
const reportVisible = ref(false); const reportTarget = ref(null); const reportForm = reactive({ status:'resolved', handleResult:'' })
const announcementVisible = ref(false); const announcementForm = reactive({ id:null, title:'', content:'', announcementType:'NOTICE', priority:'normal', status:1 })
const bannerVisible = ref(false); const bannerForm = reactive({ id:null, newsId:82, title:'', subtitle:'', imageUrl:'', sourceName:'', sortOrder:1, status:1 })
const wordVisible = ref(false); const wordForm = reactive({ id:null, word:'', category:'general', level:'medium', replacement:'', status:1 })
const dictVisible = ref(false); const dictForm = reactive({ id:null, dictType:'', dictLabel:'', dictValue:'', themeColor:'#2563eb', sortOrder:1, status:1, remark:'' })
const feedbackVisible = ref(false); const feedbackTarget = ref(null); const replyForm = reactive({ replyContent:'', status:'replied' })

function fmt(value) { return value ? String(value).replace('T',' ').slice(0,16) : '-' }
function statusText(s) { return { pending:'待审核', approved:'已通过', rejected:'已驳回' }[s] || s }
function statusTag(s) { return { pending:'warning', approved:'success', rejected:'danger' }[s] || 'info' }
function reportStatus(s) { return { pending:'待处理', processing:'处理中', resolved:'已处理', rejected:'不受理' }[s] || s }
function reportTag(s) { return { pending:'danger', processing:'warning', resolved:'success', rejected:'info' }[s] || 'info' }
function feedbackStatus(s) { return { pending:'待处理', processing:'处理中', replied:'已回复', closed:'已关闭' }[s] || s }
function feedbackTag(s) { return { pending:'warning', processing:'primary', replied:'success', closed:'info' }[s] || 'info' }
function fileSize(n) { const v = Number(n)||0; return v > 1048576 ? `${(v/1048576).toFixed(2)} MB` : `${Math.max(1,Math.round(v/1024))} KB` }

async function withLoading(task) { loading.value = true; try { await task() } catch (e) { ElMessage.error(e.response?.data?.message || '加载失败') } finally { loading.value = false } }
async function loadComments() { const res = await getManageComments({ status:commentStatus.value || undefined }); comments.value = res.result || [] }
async function loadReports() { const res = await getManageReports(); reports.value = res.result || [] }
async function loadAnnouncements() { const res = await getManageAnnouncements(); announcements.value = res.result || [] }
async function loadBanners() { const res = await getManageBanners(); banners.value = res.result || [] }
async function loadWords() { const res = await getSensitiveWords(); words.value = res.result || [] }
async function loadDicts() { const res = await getManageDicts(); dicts.value = res.result || [] }
async function loadFeedback() { const res = await getManageFeedback(); feedbackList.value = res.result || [] }
async function loadBackups() { const res = await getBackups(); backups.value = res.result || [] }

async function loadActive() {
  await withLoading(async () => {
    if (activeTab.value === 'comments') await loadComments()
    else if (activeTab.value === 'reports') await loadReports()
    else if (activeTab.value === 'announcements') await loadAnnouncements()
    else if (activeTab.value === 'banners') await loadBanners()
    else if (activeTab.value === 'sensitive') await loadWords()
    else if (activeTab.value === 'dicts') await loadDicts()
    else if (activeTab.value === 'feedback') await loadFeedback()
    else if (activeTab.value === 'backups') await loadBackups()
  })
}

async function applyCommentAudit(row, status) { try { await auditCommentApi(row.id, status); ElMessage.success('评论状态已更新'); await loadComments() } catch (e) { ElMessage.error(e.response?.data?.message || '操作失败') } }
function openReport(row) { reportTarget.value = row; Object.assign(reportForm, { status:'resolved', handleResult:'' }); reportVisible.value = true }
async function submitReportHandle() { if (!reportForm.handleResult.trim()) return ElMessage.warning('请填写处理结果'); try { await handleReport(reportTarget.value.id, reportForm); reportVisible.value=false; ElMessage.success('处理完成并已通知举报人'); await loadReports() } catch (e) { ElMessage.error(e.response?.data?.message || '处理失败') } }

function openAnnouncement(row) { Object.assign(announcementForm, row ? { ...row } : { id:null, title:'', content:'', announcementType:'NOTICE', priority:'normal', status:1 }); announcementVisible.value = true }
async function saveAnnouncementForm() { try { await saveAnnouncement(announcementForm.id, announcementForm); announcementVisible.value=false; ElMessage.success('公告已保存'); await loadAnnouncements() } catch (e) { ElMessage.error(e.response?.data?.message || '保存失败') } }
async function removeAnnouncement(id) { await ElMessageBox.confirm('确认删除该公告？','提示'); try { await deleteAnnouncement(id); ElMessage.success('已删除'); await loadAnnouncements() } catch (e) { if (e !== 'cancel') ElMessage.error('删除失败') } }

function openBanner(row) { Object.assign(bannerForm, row ? { ...row } : { id:null, newsId:82, title:'', subtitle:'', imageUrl:'', sourceName:'', sortOrder:1, status:1 }); bannerVisible.value = true }
async function saveBannerForm() { try { await saveBanner(bannerForm.id, bannerForm); bannerVisible.value=false; ElMessage.success('轮播已保存'); await loadBanners() } catch (e) { ElMessage.error(e.response?.data?.message || '保存失败') } }
async function removeBanner(id) { await ElMessageBox.confirm('确认删除该轮播？','提示'); try { await deleteBanner(id); ElMessage.success('已删除'); await loadBanners() } catch (e) { if (e !== 'cancel') ElMessage.error('删除失败') } }

function openWord(row) { Object.assign(wordForm, row ? { ...row } : { id:null, word:'', category:'general', level:'medium', replacement:'', status:1 }); wordVisible.value = true }
async function saveWordForm() { try { await saveSensitiveWord(wordForm.id, wordForm); wordVisible.value=false; ElMessage.success('敏感词已保存'); await loadWords() } catch (e) { ElMessage.error(e.response?.data?.message || '保存失败') } }
async function removeWord(id) { await ElMessageBox.confirm('确认删除该词条？','提示'); try { await deleteSensitiveWord(id); ElMessage.success('已删除'); await loadWords() } catch (e) { if (e !== 'cancel') ElMessage.error('删除失败') } }

function openDict(row) { Object.assign(dictForm, row ? { ...row } : { id:null, dictType:'', dictLabel:'', dictValue:'', themeColor:'#2563eb', sortOrder:1, status:1, remark:'' }); dictVisible.value = true }
async function saveDictForm() { try { await saveDict(dictForm.id, dictForm); dictVisible.value=false; ElMessage.success('字典已保存'); await loadDicts() } catch (e) { ElMessage.error(e.response?.data?.message || '保存失败') } }
async function removeDict(id) { await ElMessageBox.confirm('确认删除该字典项？','提示'); try { await deleteDict(id); ElMessage.success('已删除'); await loadDicts() } catch (e) { if (e !== 'cancel') ElMessage.error('删除失败') } }

function openReply(row) { feedbackTarget.value = row; Object.assign(replyForm, { replyContent:row.replyContent || '', status:row.status === 'pending' ? 'replied' : row.status }); feedbackVisible.value = true }
async function submitReply() { if (!replyForm.replyContent.trim()) return ElMessage.warning('请填写回复内容'); try { await replyFeedback(feedbackTarget.value.id, replyForm); feedbackVisible.value=false; ElMessage.success('回复已发送并通知用户'); await loadFeedback() } catch (e) { ElMessage.error(e.response?.data?.message || '回复失败') } }

async function runBackup() { backupLoading.value = true; try { const res = await triggerBackup('v1.4 运营中心手动备份'); ElMessage.success(`备份已生成：${res.result?.backupName || ''}`); await loadBackups() } catch (e) { ElMessage.error(e.response?.data?.message || '备份失败') } finally { backupLoading.value = false } }

onMounted(async () => { try { const res = await getDicts('announcement_type'); typeDicts.value = res.result || [] } catch (e) {} await loadActive() })
</script>

<style scoped>
.ops-page { min-height: 500px; }
.page-intro { margin-bottom: 14px; padding: 18px 20px; border-radius: 12px; display: flex; align-items: center; justify-content: space-between; gap: 14px; color: #fff; background: linear-gradient(115deg,#0b2d57,#1d4ed8 70%,#6d28d9); }
.page-intro h2 { margin: 0 0 4px; font-size: 20px; } .page-intro p { margin: 0; color: rgba(255,255,255,.72); font-size: 12px; }
.intro-badges { display: flex; gap: 7px; }
.intro-badges span { padding: 5px 9px; border-radius: 6px; background: rgba(255,255,255,.13); font-size: 10px; white-space: nowrap; }
.ops-tabs { padding: 6px 14px 16px; border-radius: 11px; background: #fff; border: 1px solid #dbe4ef; }
.tab-toolbar { margin-bottom: 11px; display: flex; align-items: center; gap: 10px; }
.hint { color: #94a3b8; font-size: 11px; }
.banner-thumb { width: 82px; height: 46px; object-fit: cover; border-radius: 5px; display: block; }
@media (max-width: 760px) { .page-intro { flex-direction: column; align-items: flex-start; } }
</style>

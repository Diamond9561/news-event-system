<template>
  <div class="admin-news">
    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="query" @submit.prevent>
        <el-form-item label="关键词">
          <el-input
            v-model="query.keyword"
            placeholder="标题或摘要"
            clearable
            style="width: 200px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>

        <el-form-item label="分类">
          <el-select v-model="query.categoryId" clearable placeholder="全部" style="width: 150px">
            <el-option
              v-for="item in categories"
              :key="item.id"
              :label="item.categoryName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="全部" style="width: 150px">
            <el-option v-for="item in statusOptions" :key="item.dictValue" :label="item.dictLabel" :value="item.dictValue" />
          </el-select>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>

        <el-form-item style="margin-left: auto">
          <el-button type="primary" @click="openCreate">新增新闻</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <el-table v-loading="loading" :data="list" border stripe style="width: 100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="标题" min-width="280">
          <template #default="{ row }"><button type="button" class="news-title-link" @click="openNewsDetail(row)">{{ row.title }}</button></template>
        </el-table-column>
        <el-table-column prop="categoryName" label="分类" width="100" />
        <el-table-column prop="sourceName" label="信源" width="120" />
        <el-table-column label="关联事件" width="180"><template #default="{ row }"><ExpandableText :text="row.eventName || '未关联事件'" :lines="1" :threshold="14" /></template></el-table-column>
        <el-table-column prop="region" label="地区" width="90" />

        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small" effect="plain">
              {{ statusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="发布时间" width="160">
          <template #default="{ row }">
            {{ formatTime(row.publishTime) }}
          </template>
        </el-table-column>

        <el-table-column label="操作" width="300" fixed="right">
          <template #default="{ row }">
            <div class="action-buttons">
              <el-tooltip
                :disabled="canEdit(row)"
                content="仅草稿或已驳回状态的新闻可修改"
                placement="top"
              >
                <span>
                  <el-button size="small" :disabled="!canEdit(row)" @click="openEdit(row)">
                    编辑
                  </el-button>
                </span>
              </el-tooltip>

              <el-button
                v-if="row.status === 'draft' || row.status === 'rejected'"
                size="small"
                type="primary"
                plain
                @click="handleSubmit(row)"
              >
                提交审核
              </el-button>

              <el-button
                v-if="isOwnNews(row)"
                size="small"
                @click="openRecords(row.id)"
              >
                审核记录
              </el-button>
              <el-button size="small" @click="openVersions(row)">版本/附件</el-button>
              <el-button v-if="row.status === 'draft' || row.status === 'rejected'" size="small" type="danger" link @click="handleDelete(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          background
          @size-change="fetchList"
          @current-change="fetchList"
        />
      </div>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑新闻' : '新增新闻'"
      width="760px"
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="90px"
      >
        <div class="ai-editor-box">
          <div class="ai-editor-head">
            <div><AiBadge label="AI 编辑助手" /><span class="ai-editor-note">辅助生成内容，作者可继续编辑并人工核实</span></div>
            <span v-if="aiMode" class="ai-mode" :class="aiMode === 'MODEL' ? 'model' : 'local'">{{ aiMode === 'MODEL' ? 'AI 模型' : '本地模拟' }} · {{ aiModel }}</span>
          </div>
          <div class="ai-editor-actions">
            <el-button type="primary" plain size="small" :loading="aiSummaryLoading" @click="runAiSummary">AI 生成摘要</el-button>
            <el-button type="primary" plain size="small" :loading="aiPointsLoading" @click="runAiKeyPoints">AI 提取要点</el-button>
            <el-button type="primary" plain size="small" :loading="aiRecommendLoading" @click="runAiRecommend">AI 智能分类与标签推荐</el-button>
          </div>
          <div v-if="aiRecommendation" class="ai-recommend-box">
            <div class="recommend-row"><span>推荐分类</span><button class="recommend-chip category" :class="{ adopted: Number(form.categoryId) === Number(aiRecommendation.categoryId) }" @click="adoptCategory">{{ aiRecommendation.categoryName }}</button></div>
            <div class="recommend-row"><span>推荐标签</span><button v-for="tag in aiRecommendation.tags" :key="tag.tagId" class="recommend-chip" :class="{ adopted: form.tagIds.includes(tag.tagId) }" :title="tag.reason" @click="toggleRecommendedTag(tag)">{{ tag.tagName }} {{ form.tagIds.includes(tag.tagId) ? '✓' : '+' }}</button></div>
            <p class="recommend-reason">推荐理由：{{ aiRecommendation.reason }}</p>
          </div>
          <div v-if="aiError" class="ai-error"><span>{{ aiError }}</span><button @click="retryLastAi">重试</button></div>
          <div class="ai-disclaimer">AI 生成，请人工核实；AI 只辅助编辑判断，不替代人工审核。</div>
        </div>

        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入新闻标题" />
        </el-form-item>

        <el-form-item label="分类" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 260px">
            <el-option
              v-for="item in categories"
              :key="item.id"
              :label="item.categoryName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="摘要" prop="summary">
          <el-input
            v-model="form.summary"
            type="textarea"
            :rows="3"
            placeholder="请输入摘要"
          />
        </el-form-item>

        <el-form-item label="详细介绍" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="8"
            placeholder="请输入 2-4 段详细介绍，段落之间用空行分隔"
          />
        </el-form-item>

        <el-form-item label="要点摘录" prop="keyPoints">
          <el-input
            v-model="form.keyPoints"
            type="textarea"
            :rows="3"
            placeholder="每行一条要点，建议 2-3 条"
          />
        </el-form-item>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="信源" prop="sourceId">
              <el-select v-model="form.sourceId" placeholder="选择信源" style="width: 100%">
                <el-option
                  v-for="item in sources"
                  :key="item.id"
                  :label="item.sourceName"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="地区" prop="region">
              <el-input v-model="form.region" placeholder="如：中东、欧洲、全球" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="原文链接" prop="sourceUrl">
          <el-input v-model="form.sourceUrl" placeholder="https://..." />
        </el-form-item>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="发布时间" prop="publishTime">
              <el-date-picker
                v-model="form.publishTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="选择发布时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="关联事件" prop="eventId">
              <el-select v-model="form.eventId" clearable placeholder="选填" style="width: 100%">
                <el-option
                  v-for="item in events"
                  :key="item.id"
                  :label="item.eventName"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="封面图" prop="coverImage">
              <el-select v-model="form.coverImage" placeholder="选择封面图" style="width: 100%">
                <el-option
                  v-for="item in demoImages"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="正文配图" prop="contentImage">
              <el-select v-model="form.contentImage" placeholder="选择正文配图" style="width: 100%">
                <el-option
                  v-for="item in demoImages"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row v-if="form.coverImage || form.contentImage" :gutter="16">
          <el-col :span="12">
            <div v-if="form.coverImage" class="image-preview">
              <img :src="versionedImage(form.coverImage)" alt="封面图预览" @error="imageFallback" />
              <span>封面图预览</span>
            </div>
          </el-col>
          <el-col :span="12">
            <div v-if="form.contentImage" class="image-preview">
              <img :src="versionedImage(form.contentImage)" alt="正文配图预览" @error="imageFallback" />
              <span>正文配图预览</span>
            </div>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="封面图注" prop="imageCaption">
              <el-input v-model="form.imageCaption" placeholder="描述封面照片的实际画面" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="封面署名" prop="imageCredit">
              <el-input v-model="form.imageCredit" placeholder="如：Pexels · 摄影：作者" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="正文图注" prop="contentImageCaption">
              <el-input v-model="form.contentImageCaption" placeholder="描述正文照片的实际画面" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="正文署名" prop="contentImageCredit">
              <el-input v-model="form.contentImageCredit" placeholder="如：Pexels · 摄影：作者" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="标签" prop="tagIds">
          <el-select v-model="form.tagIds" multiple placeholder="选择标签" style="width: 100%">
            <el-option
              v-for="item in tags"
              :key="item.id"
              :label="item.tagName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>

        <div v-if="editingId" class="attachment-editor">
          <div class="attachment-head"><strong>新闻附件</strong><el-upload :show-file-list="false" :http-request="uploadAttachment"><el-button size="small" type="primary" plain>上传附件</el-button></el-upload></div>
          <div v-if="formAttachments.length" class="attachment-list">
            <div v-for="file in formAttachments" :key="file.id" class="attachment-row"><span>{{ file.fileName }} <small>{{ fileSize(file.fileSize) }}</small></span><el-button link type="danger" size="small" @click="removeAttachment(file)">删除</el-button></div>
          </div>
          <span v-else class="attachment-empty">暂未上传附件，单个文件不超过 20MB。</span>
        </div>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="recordsVisible" title="审核记录" size="420px" class="admin-drawer-below-topbar">
      <div v-loading="recordsLoading">
        <ReviewTimeline :records="records" />
      </div>
    </el-drawer>

    <el-drawer v-model="detailVisible" :title="`新闻详情 · ${detailNews?.status ? statusText(detailNews.status) : ''}`" size="78%" class="admin-drawer-below-topbar">
      <div v-if="detailNews" v-loading="detailLoading" class="news-detail-drawer">
        <div class="news-detail-top">
          <div class="news-detail-tags"><el-tag effect="plain">{{ detailNews.categoryName || '未分类' }}</el-tag><el-tag :type="statusTagType(detailNews.status)">{{ statusText(detailNews.status) }}</el-tag></div>
          <span>新闻 #{{ detailNews.id }}</span>
        </div>
        <h2>{{ detailNews.title }}</h2>
        <div class="news-fact-grid">
          <div><span>信源</span><strong>{{ detailNews.sourceName || '—' }}</strong></div>
          <div><span>关联事件</span><strong>{{ detailNews.eventName || '未关联事件' }}</strong></div>
          <div><span>地区</span><strong>{{ detailNews.region || '—' }}</strong></div>
          <div><span>发布时间</span><strong>{{ formatTime(detailNews.publishTime) }}</strong></div>
          <div><span>提交/更新</span><strong>{{ formatTime(detailNews.submitTime || detailNews.updateTime) }}</strong></div>
          <div><span>阅读量</span><strong>{{ Number(detailNews.readCount || detailNews.viewCount || 0).toLocaleString() }}</strong></div>
        </div>
        <img v-if="detailNews.coverImage" class="news-detail-cover" :src="versionedImage(detailNews.coverImage)" :alt="detailNews.title" @error="imageFallback" />
        <div v-if="detailNews.imageCaption" class="news-detail-caption">封面：{{ detailNews.imageCaption }} · {{ detailNews.imageCredit || '图片来源' }}</div>
        <section class="news-detail-block"><h4>摘要</h4><p>{{ detailNews.summary || '暂无摘要' }}</p></section>
        <section v-if="detailNews.keyPoints" class="news-detail-block"><h4>要点摘录</h4><p class="pre-line">{{ detailNews.keyPoints }}</p></section>
        <section class="news-detail-block"><h4>正文</h4><img v-if="detailNews.contentImage" class="news-detail-cover" :src="versionedImage(detailNews.contentImage)" :alt="detailNews.contentImageCaption || detailNews.title" @error="imageFallback" /><div v-if="detailNews.contentImageCaption" class="news-detail-caption">正文：{{ detailNews.contentImageCaption }} · {{ detailNews.contentImageCredit || '图片来源' }}</div><p v-for="(paragraph, index) in detailParagraphs" :key="index">{{ paragraph }}</p><p v-if="!detailParagraphs.length">暂无正文内容</p></section>
        <section class="news-detail-block"><h4>原文链接</h4><a v-if="detailNews.sourceUrl" :href="detailNews.sourceUrl" target="_blank" rel="noopener noreferrer">{{ detailNews.sourceUrl }}</a><span v-else>未填写原文链接</span></section>
      </div>
      <template #footer>
        <div v-if="detailNews" class="detail-footer-actions">
          <el-button @click="detailVisible = false">关闭</el-button>
          <el-button @click="detailVisible = false; openRecords(detailNews.id)">审核记录</el-button>
          <el-button @click="openVersions(detailNews); detailVisible = false">版本 / 附件（{{ versionTotalText }}）</el-button>
          <el-button v-if="canEdit(detailNews)" type="primary" @click="editFromDetail">编辑稿件</el-button>
        </div>
      </template>
    </el-drawer>

    <el-drawer v-model="versionsVisible" :title="`版本与附件 · ${versionNewsTitle}`" size="760px" class="admin-drawer-below-topbar">
      <el-tabs v-model="versionTab" class="version-tabs">
        <el-tab-pane :label="`版本历史 (${versions.length})`" name="versions">
          <div v-loading="versionsLoading">
            <el-empty v-if="!versionsLoading && !versions.length" description="暂无历史版本" />
            <el-timeline v-else>
              <el-timeline-item v-for="version in versions" :key="version.id" :timestamp="formatTime(version.createTime)" placement="top">
                <div class="version-card" :class="{ selected: selectedVersion?.id === version.id }">
                  <div class="version-head"><el-tag size="small" effect="plain">v{{ version.versionNo }}</el-tag><strong>{{ version.title }}</strong><el-tag v-if="selectedVersion?.id === version.id" size="small" type="primary">当前查看</el-tag></div>
                  <p>{{ version.changeNote || '编辑保存自动生成版本' }} · 状态 {{ statusText(version.status) }}</p>
                  <small>修改人：{{ versionEditorName(version) }} · {{ formatTime(version.createTime) }}</small>
                  <div class="version-actions">
                    <el-button size="small" type="primary" plain @click="selectVersion(version)">查看快照与当前差异</el-button>
                    <el-button v-if="versionCanRollback" size="small" type="warning" plain @click="handleRollback(version)">回滚到此版本</el-button>
                  </div>
                </div>
              </el-timeline-item>
            </el-timeline>
            <section v-if="selectedVersion" class="version-compare-panel">
              <div class="compare-panel-head"><div><span>历史快照</span><strong>v{{ selectedVersion.versionNo }}</strong></div><span>对比当前版本</span></div>
              <div class="snapshot-meta"><el-tag size="small" effect="plain">{{ statusText(selectedVersion.status) }}</el-tag><span>修改人：{{ versionEditorName(selectedVersion) }}</span><span>{{ formatTime(selectedVersion.createTime) }}</span></div>
              <h4>与当前版本差异</h4>
              <div class="diff-list">
                <div v-for="(item, index) in currentVersionDiff" :key="index" class="diff-row" :class="item.type"><b>{{ item.type === 'same' ? '相同' : item.type === 'changed' ? '修改' : item.type === 'removed' ? '历史独有' : '当前新增' }}</b><span>{{ item.text }}</span></div>
                <p v-if="!currentVersionDiff.length" class="diff-empty">当前版本与历史快照没有正文差异</p>
              </div>
              <h4>历史标题</h4><p>{{ selectedVersion.title }}</p>
              <h4>历史摘要</h4><p>{{ selectedVersion.summary || '暂无摘要' }}</p>
              <h4>历史正文</h4><div class="snapshot-content"><p v-for="(paragraph, index) in paragraphsOf(selectedVersion.content)" :key="index">{{ paragraph }}</p><p v-if="!paragraphsOf(selectedVersion.content).length">暂无正文</p></div>
            </section>
          </div>
        </el-tab-pane>
        <el-tab-pane :label="`附件 (${versionAttachments.length})`" name="attachments">
          <div v-loading="attachmentsLoading">
            <el-empty v-if="!attachmentsLoading && !versionAttachments.length" description="暂无附件" />
            <div v-else class="attachment-cards">
              <article v-for="item in versionAttachments" :key="item.id" class="attachment-card">
                <div class="attachment-file-icon">{{ attachmentExt(item.fileName) }}</div>
                <div class="attachment-card-main"><strong>{{ item.fileName }}</strong><span>{{ item.fileType || '文件' }} · {{ fileSize(item.fileSize) }} · 上传人 {{ versionEditorName({ editorId: item.uploaderId }) }}</span><small>上传时间：{{ formatTime(item.createTime) }}</small></div>
                <div class="attachment-actions"><el-button size="small" @click="openAttachmentPreview(item)">预览</el-button><a class="el-button el-button--primary is-plain el-button--small" :href="item.fileUrl" target="_blank" rel="noopener">下载</a></div>
              </article>
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-drawer>

    <el-dialog v-model="attachmentPreviewVisible" title="附件预览" width="560px">
      <div v-if="previewAttachment" class="attachment-preview-box">
        <div class="attachment-file-icon large">{{ attachmentExt(previewAttachment.fileName) }}</div>
        <h3>{{ previewAttachment.fileName }}</h3>
        <p>文件类型：{{ previewAttachment.fileType || '未知' }} · 大小：{{ fileSize(previewAttachment.fileSize) }}</p>
        <p>上传时间：{{ formatTime(previewAttachment.createTime) }}</p>
        <el-alert title="演示附件提供文件信息预览；点击下载可在新窗口获取文件内容。" type="info" :closable="false" show-icon />
      </div>
      <template #footer><el-button @click="attachmentPreviewVisible=false">关闭</el-button><a v-if="previewAttachment" class="el-button el-button--primary" :href="previewAttachment.fileUrl" target="_blank" rel="noopener">下载附件</a></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRoute } from 'vue-router'
import { getNewsPage, getNewsDetail, createNews, updateNews, submitNews, deleteNews } from '@/api/news'
import { aiKeyPoints, aiRecommend, aiSummary } from '@/api/ai'
import { deleteNewsAttachment, getDicts, getNewsAttachments, getNewsVersions, rollbackNewsVersion, uploadNewsAttachment } from '@/api/v14'
import AiBadge from '@/components/AiBadge.vue'
import ReviewTimeline from '@/components/ReviewTimeline.vue'
import ExpandableText from '@/components/ExpandableText.vue'
import { getSourceList } from '@/api/source'
import { getEventList } from '@/api/event'
import { getTagList } from '@/api/tag'
import { getCategoryList } from '@/api/category'
import { getReviewRecords } from '@/api/review'
import { useUserStore } from '@/stores/user'
import { DEMO_IMAGES, imageFallback, versionedImage } from '@/utils/demoImages'

const userStore = useUserStore()
const route = useRoute()
const demoImages = DEMO_IMAGES

const loading = ref(false)
const saving = ref(false)
const list = ref([])
const total = ref(0)

const sources = ref([])
const events = ref([])
const tags = ref([])
const categories = ref([])
const statusOptions = ref([
  { dictLabel:'草稿', dictValue:'draft' }, { dictLabel:'待审核', dictValue:'pending' },
  { dictLabel:'已发布', dictValue:'published' }, { dictLabel:'已驳回', dictValue:'rejected' }, { dictLabel:'已下线', dictValue:'offline' },
])

const query = reactive({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  categoryId: '',
  status: '',
})

const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()

const recordsVisible = ref(false)
const recordsLoading = ref(false)
const records = ref([])
const detailVisible = ref(false)
const detailLoading = ref(false)
const detailNews = ref(null)
const versionsVisible = ref(false)
const versionsLoading = ref(false)
const versions = ref([])
const versionTab = ref('versions')
const selectedVersion = ref(null)
const versionAttachments = ref([])
const attachmentsLoading = ref(false)
const versionNews = ref(null)
const versionNewsTitle = ref('')
const versionNewsStatus = ref('')
const versionNewsId = ref(null)
const formAttachments = ref([])
const aiSummaryLoading = ref(false)
const aiPointsLoading = ref(false)
const aiRecommendLoading = ref(false)
const aiMode = ref('')
const aiModel = ref('')
const aiError = ref('')
const aiRecommendation = ref(null)
const lastAiAction = ref('')
const attachmentPreviewVisible = ref(false)
const previewAttachment = ref(null)

const form = reactive({
  title: '',
  summary: '',
  content: '',
  keyPoints: '',
  categoryId: null,
  coverImage: '',
  contentImage: '',
  contentImageCaption: '',
  contentImageCredit: '',
  imageCaption: '',
  imageCredit: '',
  sourceId: null,
  sourceUrl: '',
  publishTime: '',
  eventId: null,
  region: '',
  tagIds: [],
})

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  sourceId: [{ required: true, message: '请选择信源', trigger: 'change' }],
  sourceUrl: [{ required: true, message: '请输入原文链接', trigger: 'blur' }],
}
const versionCanRollback = computed(() => versionNewsStatus.value === 'draft' || versionNewsStatus.value === 'rejected')
const detailParagraphs = computed(() => paragraphsOf(detailNews.value?.content))
const versionTotalText = computed(() => `${versions.value.length} 个版本 / ${versionAttachments.value.length} 个附件`)
const currentVersionDiff = computed(() => diffLines(selectedVersion.value?.content, versionNews.value?.content || detailNews.value?.content))

function paragraphsOf(content) {
  return String(content || '').split(/\r?\n\s*\r?\n/).map((item) => item.trim()).filter(Boolean)
}

function diffLines(previous, current) {
  const left = paragraphsOf(previous)
  const right = paragraphsOf(current)
  const rows = Array.from({ length: left.length + 1 }, () => Array(right.length + 1).fill(0))
  for (let i = left.length - 1; i >= 0; i -= 1) {
    for (let j = right.length - 1; j >= 0; j -= 1) {
      rows[i][j] = left[i] === right[j] ? rows[i + 1][j + 1] + 1 : Math.max(rows[i + 1][j], rows[i][j + 1])
    }
  }
  const result = []
  let i = 0
  let j = 0
  while (i < left.length && j < right.length) {
    if (left[i] === right[j]) {
      result.push({ type: 'same', text: left[i] })
      i += 1
      j += 1
    } else if (rows[i + 1][j] >= rows[i][j + 1]) {
      result.push({ type: 'removed', text: left[i] })
      i += 1
    } else {
      result.push({ type: 'added', text: right[j] })
      j += 1
    }
  }
  while (i < left.length) result.push({ type: 'removed', text: left[i++] })
  while (j < right.length) result.push({ type: 'added', text: right[j++] })
  return result.filter((item) => item.type !== 'same')
}

function versionEditorName(version) {
  const id = Number(version?.editorId || version?.uploaderId || 0)
  if (Number(userStore.userInfo?.id) === id) return userStore.userInfo?.realName || userStore.userInfo?.username || `用户 #${id}`
  const names = { 1: '系统管理员', 2: '新闻编辑', 3: '审核编辑', 4: '研判分析员', 5: '普通用户', 6: '审核编辑·李雯', 7: '审核编辑·周宁' }
  return names[id] || (id ? `编辑人员 #${id}` : '系统')
}

function attachmentExt(name) {
  const ext = String(name || '').split('.').pop()
  return ext && ext !== name ? ext.toUpperCase().slice(0, 4) : 'FILE'
}

const statusMap = {
  draft: { text: '草稿', type: 'info' },
  pending: { text: '待审核', type: 'warning' },
  published: { text: '已发布', type: 'success' },
  rejected: { text: '已驳回', type: 'danger' },
  offline: { text: '已下线', type: 'info' },
}

function statusText(status) {
  return statusMap[status]?.text || status
}

function statusTagType(status) {
  return statusMap[status]?.type || 'info'
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

function canEdit(row) {
  return row.status === 'draft' || row.status === 'rejected'
}

function isOwnNews(row) {
  return row.createBy != null && Number(row.createBy) === Number(userStore.userInfo?.id)
}

function actionText(action) {
  const map = { approve: '审核通过', reject: '审核驳回', offline: '下线' }
  return map[action] || action
}

function actionTagType(action) {
  const map = { approve: 'success', reject: 'danger', offline: 'warning' }
  return map[action] || 'info'
}

async function fetchOptions() {
  const [sourceRes, eventRes, tagRes, categoryRes, dictRes] = await Promise.all([
    getSourceList(),
    getEventList(),
    getTagList(),
    getCategoryList(),
    getDicts('news_status').catch(() => ({ result: [] })),
  ])
  sources.value = sourceRes.result || []
  events.value = eventRes.result || []
  tags.value = tagRes.result || []
  categories.value = categoryRes.result || []
  if (dictRes.result?.length) statusOptions.value = dictRes.result
}

async function fetchList() {
  loading.value = true
  try {
    const res = await getNewsPage({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      keyword: query.keyword || undefined,
      categoryId: query.categoryId === '' ? undefined : query.categoryId,
      status: query.status || undefined,
    })
    const data = res.result || {}
    list.value = data.records || []
    total.value = Number(data.total || 0)
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  fetchList()
}

function handleReset() {
  query.keyword = ''
  query.categoryId = ''
  query.status = ''
  query.pageNum = 1
  fetchList()
}

function resetForm() {
  form.title = ''
  form.summary = ''
  form.content = ''
  form.keyPoints = ''
  form.categoryId = null
  form.coverImage = ''
  form.contentImage = ''
  form.contentImageCaption = ''
  form.contentImageCredit = ''
  form.imageCaption = ''
  form.imageCredit = ''
  form.sourceId = null
  form.sourceUrl = ''
  form.publishTime = ''
  form.eventId = null
  form.region = ''
  form.tagIds = []
  formAttachments.value = []
  clearAiState()
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  if (!canEdit(row)) {
    ElMessage.warning('仅草稿或已驳回状态的新闻可修改')
    return
  }
  editingId.value = row.id
  form.title = row.title || ''
  form.summary = row.summary || ''
  form.content = row.content || ''
  form.keyPoints = row.keyPoints || ''
  form.categoryId = row.categoryId || null
  form.coverImage = row.coverImage || ''
  form.contentImage = row.contentImage || ''
  form.contentImageCaption = row.contentImageCaption || ''
  form.contentImageCredit = row.contentImageCredit || ''
  form.imageCaption = row.imageCaption || ''
  form.imageCredit = row.imageCredit || ''
  form.sourceId = row.sourceId || null
  form.sourceUrl = row.sourceUrl || ''
  form.publishTime = row.publishTime ? String(row.publishTime).replace('T', ' ').slice(0, 19) : ''
  form.eventId = row.eventId || null
  form.region = row.region || ''
  form.tagIds = (row.tags || []).map(t => t.id)
  formAttachments.value = row.attachments || []
  clearAiState()
  dialogVisible.value = true
}

function clearAiState() {
  aiError.value = ''
  aiRecommendation.value = null
  aiMode.value = ''
  aiModel.value = ''
  lastAiAction.value = ''
}

function aiPayload() {
  return { title: form.title.trim(), content: form.content, summary: form.summary, keyPoints: form.keyPoints }
}

function setAiMeta(result) {
  aiMode.value = result?.mode || 'LOCAL_FALLBACK'
  aiModel.value = result?.model || 'local-v1'
}

async function runAiSummary() {
  if (!form.title.trim() && !form.content.trim()) return ElMessage.warning('请先填写标题或正文')
  aiSummaryLoading.value = true; aiError.value = ''; lastAiAction.value = 'summary'
  try {
    const res = await aiSummary(aiPayload())
    const result = res.result || {}
    form.summary = result.summary || form.summary
    setAiMeta(result); ElMessage.success('AI 摘要已填入，可继续编辑')
  } catch (e) { aiError.value = e.response?.data?.message || 'AI 摘要生成失败'; ElMessage.error(aiError.value) }
  finally { aiSummaryLoading.value = false }
}

async function runAiKeyPoints() {
  if (!form.title.trim() && !form.content.trim()) return ElMessage.warning('请先填写标题或正文')
  aiPointsLoading.value = true; aiError.value = ''; lastAiAction.value = 'points'
  try {
    const res = await aiKeyPoints(aiPayload())
    const result = res.result || {}
    form.keyPoints = (result.keyPoints || []).map((item, index) => `${index + 1}. ${item}`).join('\n')
    setAiMeta(result); ElMessage.success('已提取 3 条要点，可继续编辑')
  } catch (e) { aiError.value = e.response?.data?.message || 'AI 要点提取失败'; ElMessage.error(aiError.value) }
  finally { aiPointsLoading.value = false }
}

async function runAiRecommend() {
  if (!form.title.trim() && !form.content.trim()) return ElMessage.warning('请先填写标题或正文')
  aiRecommendLoading.value = true; aiError.value = ''; lastAiAction.value = 'recommend'
  try {
    const res = await aiRecommend({ title: form.title.trim(), content: form.content })
    aiRecommendation.value = res.result || null
    setAiMeta(res.result); ElMessage.success('已生成分类与标签建议，请点选采纳')
  } catch (e) { aiError.value = e.response?.data?.message || 'AI 分类标签推荐失败'; ElMessage.error(aiError.value) }
  finally { aiRecommendLoading.value = false }
}

function retryLastAi() {
  if (lastAiAction.value === 'summary') runAiSummary()
  else if (lastAiAction.value === 'points') runAiKeyPoints()
  else if (lastAiAction.value === 'recommend') runAiRecommend()
}

function adoptCategory() {
  if (aiRecommendation.value?.categoryId) {
    form.categoryId = aiRecommendation.value.categoryId
    ElMessage.success(`已采纳分类：${aiRecommendation.value.categoryName}`)
  }
}

function toggleRecommendedTag(tag) {
  const index = form.tagIds.indexOf(tag.tagId)
  if (index >= 0) form.tagIds.splice(index, 1)
  else form.tagIds.push(tag.tagId)
}

async function uploadAttachment(options) {
  if (!editingId.value) return ElMessage.warning('请先保存新闻再上传附件')
  try {
    const res = await uploadNewsAttachment(editingId.value, options.file)
    formAttachments.value.push(res.result)
    ElMessage.success('附件已上传')
    options.onSuccess?.(res)
  } catch (e) { options.onError?.(e); ElMessage.error(e.response?.data?.message || '附件上传失败') }
}

async function removeAttachment(file) {
  try { await deleteNewsAttachment(file.id); formAttachments.value = formAttachments.value.filter((item) => item.id !== file.id); ElMessage.success('附件已删除') }
  catch (e) { ElMessage.error(e.response?.data?.message || '删除失败') }
}

function fileSize(size) { const n = Number(size) || 0; return n > 1048576 ? `${(n / 1048576).toFixed(1)} MB` : `${Math.max(1, Math.round(n / 1024))} KB` }

async function openVersions(row) {
  if (!row?.id) return
  versionsVisible.value = true; versionsLoading.value = true; versions.value = []
  versionNewsTitle.value = row.title; versionNewsStatus.value = row.status; versionNewsId.value = row.id
  versionTab.value = 'versions'; selectedVersion.value = null; versionAttachments.value = []
  try {
    const [detailRes, versionRes, attachmentRes] = await Promise.all([
      getNewsDetail(row.id).catch(() => ({ result: row })),
      getNewsVersions(row.id),
      getNewsAttachments(row.id),
    ])
    versionNews.value = { ...row, ...(detailRes.result || {}) }
    versions.value = versionRes.result || []
    versionAttachments.value = attachmentRes.result || []
    versionNewsStatus.value = versionNews.value.status || row.status
  }
  catch (e) { ElMessage.error(e.response?.data?.message || '版本历史加载失败') }
  finally { versionsLoading.value = false }
}

async function openNewsDetail(row) {
  if (!row?.id) return
  detailNews.value = { ...row }
  detailVisible.value = true
  detailLoading.value = true
  try {
    const [detailRes, versionRes, attachmentRes] = await Promise.all([
      getNewsDetail(row.id),
      getNewsVersions(row.id).catch(() => ({ result: [] })),
      getNewsAttachments(row.id).catch(() => ({ result: [] })),
    ])
    detailNews.value = { ...row, ...(detailRes.result || {}) }
    versions.value = versionRes.result || []
    versionAttachments.value = attachmentRes.result || []
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '新闻详情加载失败')
  } finally {
    detailLoading.value = false
  }
}

function editFromDetail() {
  if (!detailNews.value) return
  const row = detailNews.value
  detailVisible.value = false
  openEdit(row)
}

function selectVersion(version) {
  selectedVersion.value = version
}

function openAttachmentPreview(item) {
  previewAttachment.value = item
  attachmentPreviewVisible.value = true
}

async function handleRollback(version) {
  await ElMessageBox.confirm(`确认将稿件回滚到 v${version.versionNo}？当前内容会自动保存为历史版本。`, '版本回滚', { type: 'warning' })
  try { await rollbackNewsVersion(versionNewsId.value, version.id); ElMessage.success('版本已回滚'); versionsVisible.value = false; fetchList() }
  catch (e) { ElMessage.error(e.response?.data?.message || '回滚失败') }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确认删除草稿《${row.title}》？附件与历史版本会同步清理。`, '删除新闻', { type: 'warning' })
  try { await deleteNews(row.id); ElMessage.success('已删除'); fetchList() }
  catch (e) { ElMessage.error(e.response?.data?.message || '删除失败') }
}

async function handleSave() {
  await formRef.value.validate()
  saving.value = true
  try {
    const payload = {
      title: form.title.trim(),
      summary: form.summary,
      content: form.content,
      keyPoints: form.keyPoints,
      categoryId: form.categoryId,
      coverImage: form.coverImage,
      contentImage: form.contentImage,
      contentImageCaption: form.contentImageCaption,
      contentImageCredit: form.contentImageCredit,
      imageCaption: form.imageCaption,
      imageCredit: form.imageCredit,
      sourceId: form.sourceId,
      sourceUrl: form.sourceUrl.trim(),
      publishTime: form.publishTime || null,
      eventId: form.eventId,
      region: form.region,
      tagIds: form.tagIds,
    }

    if (editingId.value) {
      await updateNews(editingId.value, payload)
      ElMessage.success('修改成功')
    } else {
      await createNews(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    fetchList()
  } finally {
    saving.value = false
  }
}

async function handleSubmit(row) {
  await ElMessageBox.confirm(`确认提交《${row.title}》进入审核？`, '提交审核', {
    type: 'warning',
  })
  await submitNews(row.id)
  ElMessage.success('已提交审核')
  fetchList()
}

async function openRecords(newsId) {
  recordsVisible.value = true
  recordsLoading.value = true
  records.value = []
  try {
    const res = await getReviewRecords(newsId)
    records.value = res.result || []
  } finally {
    recordsLoading.value = false
  }
}

onMounted(async () => {
  await fetchOptions()
  await fetchList()
  if (route.query.create === '1') {
    openCreate()
  }
  const editId = Number(route.query.edit)
  if (Number.isFinite(editId) && editId > 0) {
    try {
      const res = await getNewsDetail(editId)
      if (res.result) openEdit(res.result)
    } catch (e) {
      // 错误提示由 Axios 拦截器统一处理
    }
  }
})
</script>

<style scoped>
.filter-card {
  margin-bottom: 16px;
  border-radius: 8px;
}

.pagination-wrap {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.image-preview {
  margin-bottom: 16px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  color: #909399;
  font-size: 12px;
}

.image-preview img {
  width: 100%;
  height: 110px;
  object-fit: cover;
  border-radius: 6px;
  background: #eef3f9;
}

.action-buttons {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
}

.action-buttons :deep(.el-button) {
  margin-left: 0;
}

.record-item {
  padding-bottom: 4px;
}

.record-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.reviewer {
  font-size: 13px;
  color: #606266;
}

.record-comment {
  font-size: 13px;
  color: #303133;
  line-height: 1.6;
}

.ai-editor-box {
  margin-bottom: 17px;
  padding: 12px 13px;
  border-radius: 10px;
  border: 1px solid #d6d5fa;
  background: linear-gradient(135deg, #f4f3ff 0%, #eef6ff 55%, #fff5fb 100%);
}
.ai-editor-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; margin-bottom: 9px; }
.ai-editor-head > div { display: flex; align-items: center; gap: 8px; }
.ai-editor-note { color: #64748b; font-size: 11px; }
.ai-mode { padding: 3px 7px; border-radius: 5px; font-size: 10px; font-weight: 700; }
.ai-mode.model { color: #166534; background: #dcfce7; }
.ai-mode.local { color: #92400e; background: #fef3c7; }
.ai-editor-actions { display: flex; flex-wrap: wrap; gap: 7px; }
.ai-recommend-box { margin-top: 10px; padding: 9px 10px; border-radius: 8px; background: rgba(255,255,255,.8); border: 1px solid #ddd6fe; }
.recommend-row { display: flex; align-items: center; flex-wrap: wrap; gap: 6px; margin-bottom: 6px; }
.recommend-row > span { width: 56px; color: #64748b; font-size: 11px; font-weight: 700; }
.recommend-chip { padding: 4px 9px; border: 1px solid #c7d2fe; border-radius: 999px; background: #fff; color: #4338ca; font-size: 11px; cursor: pointer; }
.recommend-chip:hover, .recommend-chip.adopted { border-color: #6366f1; background: #6366f1; color: #fff; }
.recommend-chip.category { font-weight: 700; }
.recommend-reason { margin: 5px 0 0; color: #64748b; font-size: 11px; line-height: 1.55; }
.ai-error { margin-top: 8px; padding: 6px 8px; border-radius: 6px; display: flex; justify-content: space-between; background: #fef2f2; color: #b91c1c; font-size: 11px; }
.ai-error button { border: none; background: transparent; color: #b91c1c; font-weight: 700; cursor: pointer; }
.ai-disclaimer { margin-top: 8px; color: #b45309; font-size: 10px; }
.attachment-editor { margin: 5px 0 0 90px; padding: 11px; border: 1px dashed #bfdbfe; border-radius: 8px; background: #f8fbff; }
.attachment-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 7px; color: #1f4e79; font-size: 12px; }
.attachment-list { display: flex; flex-direction: column; gap: 5px; }
.attachment-row { display: flex; align-items: center; justify-content: space-between; padding: 5px 7px; border-radius: 6px; background: #fff; border: 1px solid #dbe4ef; font-size: 11px; }
.attachment-row small { color: #94a3b8; }
.attachment-empty { color: #94a3b8; font-size: 11px; }
.version-card { padding: 10px 11px; border: 1px solid #dbe4ef; border-radius: 8px; background: #f8fafc; }
.version-head { display: flex; align-items: center; gap: 7px; }
.version-head strong { color: #334155; font-size: 13px; }
.version-card p { margin: 6px 0 4px; color: #64748b; font-size: 12px; line-height: 1.55; }
.version-card small { display: block; margin-bottom: 7px; color: #94a3b8; font-size: 10px; }
.news-title-link { max-width: 100%; padding: 0 0 2px; border: 0; background-color: transparent; background-image: linear-gradient(currentColor, currentColor); background-repeat: no-repeat; background-position: 0 100%; background-size: 0 1px; color: inherit; font: inherit; font-weight: inherit; line-height: 1.55; text-align: left; cursor: pointer; transition: color .18s, background-size .18s; }
.news-title-link:hover { color: #475569; background-size: 100% 1px; }
:global(.admin-drawer-below-topbar) { top: 64px !important; height: calc(100% - 64px) !important; }
.news-detail-drawer { min-height: 260px; padding: 0 4px 8px; }
.news-detail-top { display: flex; align-items: center; justify-content: space-between; color: #94a3b8; font-size: 11px; }
.news-detail-tags { display: flex; gap: 6px; }
.news-detail-drawer h2 { margin: 14px 0; color: #172b45; font-size: 25px; line-height: 1.45; }
.news-fact-grid { display: grid; grid-template-columns: repeat(3,minmax(0,1fr)); gap: 8px 11px; }
.news-fact-grid > div { padding: 9px 11px; border: 1px solid #e2e8f0; border-radius: 8px; background: #f8fafc; }
.news-fact-grid span { display: block; color: #94a3b8; font-size: 10px; }
.news-fact-grid strong { display: block; margin-top: 3px; color: #334155; font-size: 12px; }
.news-detail-cover { display: block; width: 100%; max-height: 360px; margin-top: 14px; border-radius: 11px; object-fit: cover; background: #eef3f9; }
.news-detail-caption { margin: 6px 0 10px; color: #94a3b8; font-size: 11px; }
.news-detail-block { margin-top: 17px; }
.news-detail-block h4 { margin: 0 0 7px; padding-left: 9px; border-left: 3px solid #2563eb; color: #27384f; font-size: 14px; }
.news-detail-block p { margin: 0 0 9px; color: #475569; font-size: 14px; line-height: 1.9; white-space: pre-wrap; }
.news-detail-block a { color: #2563eb; font-size: 13px; word-break: break-all; }
.news-detail-block > span { color: #94a3b8; font-size: 12px; }
.detail-footer-actions { display: flex; justify-content: flex-end; flex-wrap: wrap; gap: 8px; }
.version-tabs :deep(.el-tabs__content) { padding-top: 5px; }
.version-card { cursor: default; transition: border-color .18s, box-shadow .18s; }
.version-card.selected { border-color: #60a5fa; background: #eff6ff; box-shadow: 0 4px 14px rgba(37,99,235,.12); }
.version-actions { display: flex; flex-wrap: wrap; gap: 7px; margin-top: 8px; }
.version-compare-panel { margin-top: 15px; padding: 15px; border: 1px solid #cbd5e1; border-radius: 11px; background: #fff; box-shadow: 0 8px 22px rgba(15,23,42,.07); }
.compare-panel-head { display: flex; align-items: center; justify-content: space-between; padding-bottom: 10px; border-bottom: 1px solid #e2e8f0; color: #64748b; font-size: 11px; }
.compare-panel-head > div { display: flex; align-items: baseline; gap: 9px; }
.compare-panel-head strong { color: #1d4ed8; font-size: 18px; }
.snapshot-meta { display: flex; align-items: center; flex-wrap: wrap; gap: 8px; margin: 9px 0; color: #64748b; font-size: 11px; }
.version-compare-panel h4 { margin: 13px 0 5px; color: #334155; font-size: 12px; }
.version-compare-panel > p, .snapshot-content p { margin: 0 0 7px; color: #475569; font-size: 13px; line-height: 1.75; white-space: pre-wrap; }
.diff-list { display: flex; flex-direction: column; gap: 6px; }
.diff-row { display: grid; grid-template-columns: 62px minmax(0,1fr); gap: 8px; padding: 7px 9px; border-radius: 7px; font-size: 12px; line-height: 1.65; }
.diff-row b { font-size: 10px; }
.diff-row.removed { background: #fff1f2; color: #9f1239; }
.diff-row.added { background: #ecfdf5; color: #166534; }
.diff-row.same { background: #f8fafc; color: #64748b; }
.diff-empty { color: #94a3b8; font-size: 12px; }
.attachment-cards { display: flex; flex-direction: column; gap: 10px; }
.attachment-card { display: flex; align-items: center; gap: 12px; padding: 12px; border: 1px solid #dbe4ef; border-radius: 10px; background: #fbfdff; }
.attachment-file-icon { flex-shrink: 0; width: 44px; height: 48px; border-radius: 9px; display: grid; place-items: center; color: #fff; background: linear-gradient(145deg,#2563eb,#60a5fa); font-size: 10px; font-weight: 800; box-shadow: 0 5px 12px rgba(37,99,235,.2); }
.attachment-file-icon.large { width: 66px; height: 72px; margin: 0 auto 12px; font-size: 14px; }
.attachment-card-main { flex: 1; min-width: 0; }
.attachment-card-main strong { display: block; overflow-wrap: anywhere; color: #27384f; font-size: 13px; }
.attachment-card-main span { display: block; margin-top: 3px; color: #64748b; font-size: 11px; }
.attachment-card-main small { display: block; margin-top: 3px; color: #94a3b8; font-size: 10px; }
.attachment-actions { flex-shrink: 0; display: flex; gap: 6px; }
.attachment-preview-box { text-align: center; }
.attachment-preview-box h3 { margin: 0 0 8px; color: #27384f; overflow-wrap: anywhere; }
.attachment-preview-box p { margin: 4px 0; color: #64748b; font-size: 12px; }
.attachment-preview-box :deep(.el-alert) { margin-top: 14px; text-align: left; }
</style>

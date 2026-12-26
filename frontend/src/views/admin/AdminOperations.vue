<template>
  <div class="ops-page" v-loading="loading">
    <div class="page-intro">
      <div><h2>内容与系统运营</h2><p>统一处理评论、举报、公告、轮播、字典、敏感词、反馈和备份；所有操作受角色权限表约束。</p></div>
      <div class="intro-badges"><span>角色：{{ userStore.roleCode }}</span><span>v1.5.2 运营中心</span></div>
    </div>

    <el-tabs v-model="activeTab" class="ops-tabs" @tab-change="handleTabChange">
      <el-tab-pane label="评论审核" name="comments">
        <div class="tab-toolbar">
          <el-radio-group v-model="commentStatus" size="small" @change="handleCommentStatusChange">
            <el-radio-button value="pending">待审核</el-radio-button><el-radio-button value="approved">已通过</el-radio-button><el-radio-button value="rejected">已驳回</el-radio-button><el-radio-button value="">全部</el-radio-button>
          </el-radio-group>
          <span class="hint">当前 {{ comments.length }} 条，通过后立即在前台新闻详情页展示。</span>
          <el-button size="small" @click="loadComments">刷新</el-button>
        </div>
        <el-table :data="comments" border stripe :row-class-name="commentRowClass" @row-click="toggleExpandedComment">
          <el-table-column prop="id" label="ID" width="62" /><el-table-column prop="userName" label="用户" width="90" /><el-table-column label="所属新闻" min-width="230"><template #default="{row}"><button type="button" class="ops-news-link" @click.stop="jumpToNews(row)">{{ row.newsTitle }}</button></template></el-table-column><el-table-column label="评论内容" min-width="330"><template #default="{row}"><div class="comment-expand-cell" :class="{ expanded: isCommentExpanded(row) }" @click.stop="toggleExpandedComment(row)"><span :class="{ clamped: !isCommentExpanded(row) }">{{ row.content }}</span><button v-if="String(row.content || '').length > 42" type="button">{{ isCommentExpanded(row) ? '收起 ▴' : '展开全文 ▾' }}</button></div></template></el-table-column>
          <el-table-column label="状态" width="88"><template #default="{row}"><el-tag size="small" :type="statusTag(row.auditStatus)">{{ statusText(row.auditStatus) }}</el-tag></template></el-table-column>
          <el-table-column label="时间" width="145"><template #default="{row}">{{ fmt(row.createTime) }}</template></el-table-column>
          <el-table-column label="操作" width="210" fixed="right"><template #default="{row}"><el-button size="small" link type="primary" @click="openCommentDetail(row)">查看</el-button><el-button size="small" link type="success" :disabled="row.auditStatus==='approved'" @click="applyCommentAudit(row,'approved')">通过</el-button><el-button size="small" link type="danger" :disabled="row.auditStatus==='rejected'" @click="applyCommentAudit(row,'rejected')">驳回</el-button></template></el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="举报处理" name="reports">
        <div class="tab-toolbar"><span class="hint">共 {{ reports.length }} 条举报，点击“查看并处理”可核对被举报内容全文后再决定处理方式。</span><el-button size="small" @click="loadReports">刷新</el-button></div>
        <el-table :data="reports" border stripe>
          <el-table-column prop="id" label="ID" width="62" /><el-table-column label="对象" width="90"><template #default="{row}"><el-tag size="small" effect="plain">{{ reportTargetText(row.targetType) }}</el-tag></template></el-table-column>
          <el-table-column label="被举报内容" min-width="250"><template #default="{row}"><button type="button" class="plain-title-link" @click="openReport(row)">{{ row.targetTitle || '关联内容' }}</button></template></el-table-column><el-table-column prop="reporterName" label="举报人" width="95" /><el-table-column label="举报类型" width="105"><template #default="{row}">{{ reportReasonText(row.reasonType) }}</template></el-table-column>
          <el-table-column label="状态" width="90"><template #default="{row}"><el-tag size="small" :type="reportTag(row.status)">{{ reportStatus(row.status) }}</el-tag></template></el-table-column>
          <el-table-column label="操作" width="125" fixed="right"><template #default="{row}"><el-button size="small" type="primary" plain @click="openReport(row)">查看并处理</el-button></template></el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane v-if="canAdmin" label="系统公告" name="announcements">
        <div class="tab-toolbar"><el-button type="primary" size="small" @click="openAnnouncement()">发布公告</el-button><span class="hint">状态包含已发布、草稿、已下线；正文支持完整多段内容。</span></div>
        <el-table :data="announcements" border stripe>
          <el-table-column prop="id" label="ID" width="62" /><el-table-column label="标题" min-width="250"><template #default="{row}"><button type="button" class="plain-title-link" @click="openAnnouncementPreview(row)">{{ row.title }}</button></template></el-table-column><el-table-column label="类型" width="90"><template #default="{row}">{{ announcementTypeText(row.announcementType) }}</template></el-table-column>
          <el-table-column label="状态" width="95"><template #default="{row}"><el-tag size="small" :type="announcementStatusTag(row.status)">{{ announcementStatusText(row.status) }}</el-tag></template></el-table-column>
          <el-table-column prop="publisherName" label="发布人" width="100" /><el-table-column label="发布时间" width="145"><template #default="{row}">{{ fmt(row.publishTime) }}</template></el-table-column>
          <el-table-column label="操作" width="210" fixed="right"><template #default="{row}"><el-button link type="primary" size="small" @click="openAnnouncementPreview(row)">查看</el-button><el-button link type="primary" size="small" @click="openAnnouncement(row)">编辑</el-button><el-button link type="danger" size="small" @click="removeAnnouncement(row.id)">删除</el-button></template></el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane v-if="canAdmin" label="首页轮播" name="banners">
        <div class="tab-toolbar"><el-button type="primary" size="small" @click="openBanner()">新增轮播</el-button><span class="hint">当前上线 {{ banners.filter(item => item.status === 1).length }} 条，与首页轮播实际配置一致。</span></div>
        <el-table :data="banners" border stripe><el-table-column prop="id" label="ID" width="62" /><el-table-column label="图片" width="110"><template #default="{row}"><img :src="versionedImage(row.imageUrl)" class="banner-thumb" /></template></el-table-column><el-table-column label="标题" min-width="260"><template #default="{row}"><button type="button" class="plain-title-link" @click="openBannerPreview(row)">{{ row.title }}</button></template></el-table-column><el-table-column prop="sourceName" label="来源" width="130" /><el-table-column prop="sortOrder" label="排序" width="65" /><el-table-column label="状态" width="80"><template #default="{row}"><el-tag size="small" :type="row.status===1?'success':'info'">{{ row.status===1?'上线':'下线' }}</el-tag></template></el-table-column><el-table-column label="操作" width="200" fixed="right"><template #default="{row}"><el-button link type="primary" size="small" @click="openBannerPreview(row)">查看</el-button><el-button link type="primary" size="small" @click="openBanner(row)">编辑</el-button><el-button link type="danger" size="small" @click="removeBanner(row.id)">删除</el-button></template></el-table-column></el-table>
      </el-tab-pane>

      <el-tab-pane label="敏感词" name="sensitive">
        <div class="tab-toolbar"><el-button type="primary" size="small" @click="openWord()">新增词条</el-button><span class="hint">用于评论和稿件提交时自动校验；“拦截”直接阻止提交，“提示”用于人工复核。</span></div>
        <el-table :data="words" border stripe><el-table-column prop="id" label="ID" width="62" /><el-table-column label="敏感词" width="180"><template #default="{row}"><button type="button" class="plain-title-link" @click="openWordDetail(row)">{{ row.word }}</button></template></el-table-column><el-table-column prop="category" label="分类" width="110" /><el-table-column label="等级" width="90"><template #default="{row}"><el-tag size="small" :type="row.level==='high'?'danger':'warning'" effect="plain">{{ wordLevelText(row.level) }}</el-tag></template></el-table-column><el-table-column prop="replacement" label="处理建议" min-width="170" /><el-table-column label="状态" width="100"><template #default="{row}"><el-switch :model-value="row.status" :active-value="1" :inactive-value="0" inline-prompt active-text="启" inactive-text="停" @change="(value) => toggleWordStatus(row, value)" /></template></el-table-column><el-table-column label="添加时间" width="145"><template #default="{row}">{{ fmt(row.createTime) }}</template></el-table-column><el-table-column label="操作" width="130" fixed="right"><template #default="{row}"><el-button link type="primary" size="small" @click="openWordDetail(row)">查看</el-button><el-button link type="primary" size="small" @click="openWord(row)">编辑</el-button><el-button link type="danger" size="small" @click="removeWord(row.id)">删除</el-button></template></el-table-column></el-table>
      </el-tab-pane>

      <el-tab-pane v-if="canAdmin" label="数据字典" name="dicts">
        <div class="tab-toolbar"><el-button type="primary" size="small" @click="openDict()">新增字典</el-button><span class="hint">共 {{ dicts.length }} 个字典项，前端状态下拉、标签颜色和导出枚举均读取此表。</span></div>
        <el-table :data="dicts" border stripe max-height="580"><el-table-column prop="dictType" label="字典类型" width="165" /><el-table-column label="显示名称" width="160"><template #default="{row}"><button type="button" class="plain-title-link" @click="openDictDetail(row)">{{ row.dictLabel }}</button></template></el-table-column><el-table-column prop="dictValue" label="值" width="145" /><el-table-column prop="sortOrder" label="排序" width="65" /><el-table-column label="状态" width="80"><template #default="{row}"><el-tag size="small" :type="row.status===1?'success':'info'">{{ row.status===1?'启用':'停用' }}</el-tag></template></el-table-column><el-table-column prop="remark" label="备注" min-width="180" /><el-table-column label="操作" width="160"><template #default="{row}"><el-button link type="primary" size="small" @click="openDictDetail(row)">查看</el-button><el-button link type="primary" size="small" @click="openDict(row)">编辑</el-button><el-button link type="danger" size="small" @click="removeDict(row.id)">删除</el-button></template></el-table-column></el-table>
      </el-tab-pane>

      <el-tab-pane v-if="canAdmin" label="用户反馈" name="feedback">
        <div class="tab-toolbar"><span class="hint">共 {{ feedbackList.length }} 条反馈，可查看全文、联系方式并回复；回复后用户会收到站内通知。</span><el-button size="small" @click="loadFeedback">刷新</el-button></div>
        <el-table :data="feedbackList" border stripe><el-table-column prop="id" label="ID" width="62" /><el-table-column prop="userName" label="反馈人" width="95" /><el-table-column label="类型" width="95"><template #default="{row}">{{ feedbackTypeText(row.feedbackType) }}</template></el-table-column><el-table-column label="标题" min-width="210"><template #default="{row}"><button type="button" class="plain-title-link" @click="openReply(row)">{{ row.title }}</button></template></el-table-column><el-table-column label="内容" min-width="300"><template #default="{row}"><ExpandableText :text="row.content" :lines="1" :threshold="24" /></template></el-table-column><el-table-column label="状态" width="90"><template #default="{row}"><el-tag size="small" :type="feedbackTag(row.status)">{{ feedbackStatus(row.status) }}</el-tag></template></el-table-column><el-table-column label="操作" width="120" fixed="right"><template #default="{row}"><el-button size="small" type="primary" plain @click="openReply(row)">查看/回复</el-button></template></el-table-column></el-table>
      </el-tab-pane>

      <el-tab-pane v-if="canAdmin" label="数据备份" name="backups">
        <div class="tab-toolbar"><el-button type="primary" size="small" :loading="backupLoading" @click="runBackup">立即生成逻辑备份</el-button><span class="hint">共 {{ backups.length }} 条记录，触发后自动写入操作日志。</span></div>
        <el-table :data="backups" border stripe><el-table-column prop="id" label="ID" width="62" /><el-table-column label="备份文件" min-width="280"><template #default="{row}"><button type="button" class="plain-title-link" @click="openBackupDetail(row)">{{ row.backupName }}</button></template></el-table-column><el-table-column label="大小" width="105"><template #default="{row}">{{ fileSize(row.fileSize) }}</template></el-table-column><el-table-column label="状态" width="85"><template #default="{row}"><el-tag size="small" :type="row.status==='success'?'success':'danger'">{{ row.status==='success'?'成功':'失败' }}</el-tag></template></el-table-column><el-table-column label="时间" width="150"><template #default="{row}">{{ fmt(row.createTime) }}</template></el-table-column><el-table-column label="操作" width="90"><template #default="{row}"><el-button link type="primary" size="small" @click="openBackupDetail(row)">查看</el-button></template></el-table-column></el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="commentDetailVisible" title="评论详情" width="620px">
      <div v-if="commentDetail" class="detail-stack">
        <div class="detail-badges"><el-tag :type="statusTag(commentDetail.auditStatus)">{{ statusText(commentDetail.auditStatus) }}</el-tag><span>评论人：{{ commentDetail.userName }}</span><span>{{ fmt(commentDetail.createTime) }}</span></div>
        <div class="detail-quote"><label>所属新闻</label><strong>{{ commentDetail.newsTitle }}</strong><p>{{ commentDetail.content }}</p></div>
        <div class="detail-meta-grid"><div><span>点赞</span><strong>{{ commentDetail.likeCount || 0 }}</strong></div><div><span>回复</span><strong>{{ commentDetail.replyCount || 0 }}</strong></div><div><span>评论ID</span><strong>#{{ commentDetail.id }}</strong></div></div>
      </div>
      <template #footer><el-button @click="commentDetailVisible=false">关闭</el-button><el-button @click="jumpToComment">跳转新闻详情定位评论</el-button><el-button type="success" @click="applyCommentAudit(commentDetail,'approved'); commentDetailVisible=false">通过</el-button><el-button type="danger" @click="applyCommentAudit(commentDetail,'rejected'); commentDetailVisible=false">驳回</el-button></template>
    </el-dialog>

    <el-dialog v-model="reportVisible" title="举报详情与处理" width="680px">
      <template v-if="reportTarget">
        <div class="detail-stack">
          <div class="detail-badges"><el-tag effect="plain">{{ reportTargetText(reportTarget.targetType) }}</el-tag><el-tag :type="reportTag(reportTarget.status)">{{ reportStatus(reportTarget.status) }}</el-tag></div>
          <div class="detail-meta-grid"><div><span>举报人</span><strong>{{ reportTarget.reporterName || '-' }}</strong></div><div><span>举报类型</span><strong>{{ reportReasonText(reportTarget.reasonType) }}</strong></div><div><span>举报时间</span><strong>{{ fmt(reportTarget.createTime) }}</strong></div></div>
          <div class="detail-quote"><label>被举报对象</label><strong>{{ reportTarget.targetTitle || '关联内容' }}</strong><p class="full-text">{{ reportTarget.targetContent || '未找到被举报内容全文' }}</p><small v-if="reportTarget.targetAuthor">内容作者：{{ reportTarget.targetAuthor }}</small></div>
          <div class="detail-quote"><label>举报说明</label><p>{{ reportTarget.description || '举报人未填写补充说明' }}</p></div>
          <el-form label-width="90px"><el-form-item label="处理方式"><el-radio-group v-model="reportForm.action"><el-radio value="DELETE_CONTENT">删除内容</el-radio><el-radio value="WARN_USER">警告用户</el-radio><el-radio value="REJECT_REPORT">驳回举报</el-radio></el-radio-group></el-form-item><el-form-item label="处理意见"><el-input v-model="reportForm.handleResult" type="textarea" :rows="3" placeholder="填写处理依据与结果，将通知举报人" /></el-form-item></el-form>
        </div>
      </template>
      <template #footer><el-button @click="reportVisible=false">取消</el-button><el-button type="primary" :disabled="['resolved','rejected'].includes(reportTarget?.status)" @click="submitReportHandle">确认处理</el-button></template>
    </el-dialog>

    <el-dialog v-model="announcementPreviewVisible" :title="announcementPreview?.title || '公告详情'" width="680px"><div v-if="announcementPreview" class="announcement-preview"><div class="detail-badges"><el-tag>{{ announcementTypeText(announcementPreview.announcementType) }}</el-tag><el-tag :type="announcementStatusTag(announcementPreview.status)">{{ announcementStatusText(announcementPreview.status) }}</el-tag><span>发布人：{{ announcementPreview.publisherName || '系统管理员' }}</span><span>{{ announcementPreview.publisherDepartment || '系统管理部' }}</span><span>{{ fmt(announcementPreview.publishTime) }}</span></div><h3>{{ announcementPreview.title }}</h3><div class="announcement-body"><p v-for="(paragraph,index) in String(announcementPreview.content||'').split(/\r?\n+/).filter(Boolean)" :key="index">{{ paragraph }}</p></div></div><template #footer><el-button @click="announcementPreviewVisible=false">关闭</el-button><el-button type="primary" @click="announcementPreviewVisible=false; openAnnouncement(announcementPreview)">编辑公告</el-button></template></el-dialog>

    <el-dialog v-model="announcementVisible" :title="announcementForm.id?'编辑公告':'发布公告'" width="640px"><el-form label-width="95px"><el-form-item label="标题"><el-input v-model="announcementForm.title" /></el-form-item><el-form-item label="类型"><el-select v-model="announcementForm.announcementType" style="width:180px"><el-option v-for="item in typeDicts" :key="item.id" :label="item.dictLabel" :value="item.dictValue" /></el-select></el-form-item><el-form-item label="优先级"><el-radio-group v-model="announcementForm.priority"><el-radio-button value="normal">普通</el-radio-button><el-radio-button value="high">重要</el-radio-button><el-radio-button value="urgent">紧急</el-radio-button></el-radio-group></el-form-item><el-form-item label="公告正文"><el-input v-model="announcementForm.content" type="textarea" :rows="9" placeholder="建议输入 3-5 段完整正文，包含背景、安排、注意事项与落款" /></el-form-item><el-form-item label="发布时间"><el-date-picker v-model="announcementForm.publishTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" /></el-form-item><el-form-item label="状态"><el-select v-model="announcementForm.status" style="width:180px"><el-option label="已发布" :value="1" /><el-option label="草稿" :value="2" /><el-option label="已下线" :value="0" /></el-select></el-form-item></el-form><template #footer><el-button @click="announcementVisible=false">取消</el-button><el-button type="primary" @click="saveAnnouncementForm">保存</el-button></template></el-dialog>

    <el-dialog v-model="bannerPreviewVisible" title="轮播详情" width="660px"><div v-if="bannerPreview" class="banner-preview"><img :src="versionedImage(bannerPreview.imageUrl)" :alt="bannerPreview.title" /><h3>{{ bannerPreview.title }}</h3><p>{{ bannerPreview.subtitle }}</p><div class="detail-meta-grid"><div><span>来源</span><strong>{{ bannerPreview.sourceName }}</strong></div><div><span>关联新闻</span><strong>#{{ bannerPreview.newsId }}</strong></div><div><span>排序</span><strong>{{ bannerPreview.sortOrder }}</strong></div><div><span>状态</span><strong>{{ bannerPreview.status===1?'上线':'下线' }}</strong></div><div><span>开始时间</span><strong>{{ fmt(bannerPreview.startTime) }}</strong></div><div><span>结束时间</span><strong>{{ fmt(bannerPreview.endTime) }}</strong></div></div><div class="banner-news-entry"><span>关联新闻标题、摘要和正文可在新闻详情中查看</span><el-button type="primary" plain size="small" @click="jumpToBannerNews(bannerPreview)">打开关联新闻</el-button></div></div><template #footer><el-button @click="bannerPreviewVisible=false">关闭</el-button><el-button type="primary" @click="bannerPreviewVisible=false; openBanner(bannerPreview)">编辑轮播</el-button></template></el-dialog>

    <el-dialog v-model="bannerVisible" :title="bannerForm.id?'编辑轮播':'新增轮播'" width="590px"><el-form label-width="95px"><el-form-item label="关联新闻ID"><el-input-number v-model="bannerForm.newsId" :min="1" controls-position="right" /></el-form-item><el-form-item label="标题"><el-input v-model="bannerForm.title" disabled placeholder="保存时自动同步关联新闻标题" /></el-form-item><el-form-item label="副标题"><el-input v-model="bannerForm.subtitle" type="textarea" :rows="2" /></el-form-item><el-form-item label="图片地址"><el-input v-model="bannerForm.imageUrl" disabled placeholder="保存时自动同步关联新闻封面" /></el-form-item><el-form-item label="来源"><el-input v-model="bannerForm.sourceName" /></el-form-item><el-form-item label="排序"><el-input-number v-model="bannerForm.sortOrder" :min="1" /></el-form-item><el-form-item label="上线"><el-switch v-model="bannerForm.status" :active-value="1" :inactive-value="0" /></el-form-item></el-form><template #footer><el-button @click="bannerVisible=false">取消</el-button><el-button type="primary" @click="saveBannerForm">保存</el-button></template></el-dialog>

    <el-dialog v-model="wordVisible" :title="wordForm.id?'编辑敏感词':'新增敏感词'" width="500px"><el-form label-width="88px"><el-form-item label="词条"><el-input v-model="wordForm.word" /></el-form-item><el-form-item label="分类"><el-input v-model="wordForm.category" /></el-form-item><el-form-item label="等级"><el-select v-model="wordForm.level" style="width:100%"><el-option label="提示（低）" value="low" /><el-option label="提示（中）" value="medium" /><el-option label="拦截（高）" value="high" /></el-select></el-form-item><el-form-item label="替换建议"><el-input v-model="wordForm.replacement" /></el-form-item><el-form-item label="启用"><el-switch v-model="wordForm.status" :active-value="1" :inactive-value="0" /></el-form-item></el-form><template #footer><el-button @click="wordVisible=false">取消</el-button><el-button type="primary" @click="saveWordForm">保存</el-button></template></el-dialog>

    <el-dialog v-model="dictVisible" :title="dictForm.id?'编辑字典':'新增字典'" width="520px"><el-form label-width="95px"><el-form-item label="字典类型"><el-input v-model="dictForm.dictType" /></el-form-item><el-form-item label="显示名称"><el-input v-model="dictForm.dictLabel" /></el-form-item><el-form-item label="字典值"><el-input v-model="dictForm.dictValue" /></el-form-item><el-form-item label="主题色"><el-input v-model="dictForm.themeColor" placeholder="#2563eb" /></el-form-item><el-form-item label="排序"><el-input-number v-model="dictForm.sortOrder" :min="0" /></el-form-item><el-form-item label="启用"><el-switch v-model="dictForm.status" :active-value="1" :inactive-value="0" /></el-form-item></el-form><template #footer><el-button @click="dictVisible=false">取消</el-button><el-button type="primary" @click="saveDictForm">保存</el-button></template></el-dialog>

    <el-dialog v-model="wordDetailVisible" title="敏感词详情" width="560px"><div v-if="wordDetail" class="detail-stack"><div class="detail-badges"><el-tag :type="wordDetail.level==='high'?'danger':'warning'">{{ wordLevelText(wordDetail.level) }}</el-tag><el-tag :type="wordDetail.status===1?'success':'info'">{{ wordDetail.status===1?'启用':'停用' }}</el-tag></div><div class="detail-meta-grid"><div><span>敏感词</span><strong>{{ wordDetail.word }}</strong></div><div><span>分类</span><strong>{{ wordDetail.category || '-' }}</strong></div><div><span>添加时间</span><strong>{{ fmt(wordDetail.createTime) }}</strong></div></div><div class="detail-quote"><label>处理建议</label><p>{{ wordDetail.replacement || '无替换建议' }}</p></div><div class="detail-quote"><label>校验说明</label><p>{{ wordDetail.level==='high' ? '命中后直接拦截评论或稿件提交，由管理员维护。' : '命中后提示编辑或审核人员人工复核。' }}</p></div></div><template #footer><el-button @click="wordDetailVisible=false">关闭</el-button><el-button type="primary" @click="editFromWordDetail">编辑词条</el-button></template></el-dialog>

    <el-dialog v-model="dictDetailVisible" title="数据字典详情" width="560px"><div v-if="dictDetail" class="detail-stack"><div class="detail-badges"><el-tag>{{ dictDetail.dictType }}</el-tag><el-tag :type="dictDetail.status===1?'success':'info'">{{ dictDetail.status===1?'启用':'停用' }}</el-tag></div><div class="detail-meta-grid"><div><span>显示名称</span><strong>{{ dictDetail.dictLabel }}</strong></div><div><span>字典值</span><strong>{{ dictDetail.dictValue }}</strong></div><div><span>排序</span><strong>{{ dictDetail.sortOrder }}</strong></div></div><div class="detail-quote"><label>备注</label><p>{{ dictDetail.remark || '无备注' }}</p></div><div class="detail-quote"><label>主题色</label><p><i class="dict-color-dot" :style="{ background: dictDetail.themeColor || '#2563eb' }"></i>{{ dictDetail.themeColor || '#2563eb' }}</p></div></div><template #footer><el-button @click="dictDetailVisible=false">关闭</el-button><el-button type="primary" @click="editFromDictDetail">编辑字典</el-button></template></el-dialog>

    <el-dialog v-model="feedbackVisible" title="用户反馈详情" width="620px"><template v-if="feedbackTarget"><div class="detail-stack"><div class="detail-badges"><el-tag>{{ feedbackTypeText(feedbackTarget.feedbackType) }}</el-tag><el-tag :type="feedbackTag(feedbackTarget.status)">{{ feedbackStatus(feedbackTarget.status) }}</el-tag></div><div class="detail-meta-grid"><div><span>反馈人</span><strong>{{ feedbackTarget.userName || '用户#'+feedbackTarget.userId }}</strong></div><div><span>联系方式</span><strong>{{ feedbackTarget.contact || '未填写' }}</strong></div><div><span>提交时间</span><strong>{{ fmt(feedbackTarget.createTime) }}</strong></div></div><div class="detail-quote"><label>{{ feedbackTarget.title }}</label><p class="full-text">{{ feedbackTarget.content }}</p></div><div v-if="feedbackTarget.replyContent" class="detail-reply"><label>已回复内容</label><p>{{ feedbackTarget.replyContent }}</p><small>{{ feedbackTarget.replyTime ? fmt(feedbackTarget.replyTime) : '' }}</small></div><el-form label-width="88px"><el-form-item label="回复内容"><el-input v-model="replyForm.replyContent" type="textarea" :rows="4" /></el-form-item><el-form-item label="处理状态"><el-select v-model="replyForm.status" style="width:180px"><el-option label="已回复" value="replied" /><el-option label="处理中" value="processing" /><el-option label="已关闭" value="closed" /></el-select></el-form-item></el-form></div></template><template #footer><el-button @click="feedbackVisible=false">取消</el-button><el-button type="primary" @click="submitReply">发送回复</el-button></template></el-dialog>

    <el-dialog v-model="backupDetailVisible" title="备份记录详情" width="600px"><div v-if="backupTarget" class="detail-stack"><div class="detail-badges"><el-tag :type="backupTarget.status==='success'?'success':'danger'">{{ backupTarget.status==='success'?'成功':'失败' }}</el-tag><span>{{ fmt(backupTarget.createTime) }}</span></div><div class="detail-meta-grid"><div><span>文件大小</span><strong>{{ fileSize(backupTarget.fileSize) }}</strong></div><div><span>关联日志ID</span><strong>#{{ backupTarget.operationLogId || '-' }}</strong></div><div><span>完成时间</span><strong>{{ fmt(backupTarget.finishTime) }}</strong></div></div><div class="detail-quote"><label>备份路径</label><p class="path-text">{{ backupTarget.backupPath }}</p></div><div class="detail-quote"><label>备注</label><p>{{ backupTarget.remark || '无备注' }}</p></div></div><template #footer><el-button type="primary" @click="backupDetailVisible=false">关闭</el-button></template></el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import ExpandableText from '@/components/ExpandableText.vue'
import { versionedImage } from '@/utils/demoImages'
import {
  auditComment as auditCommentApi, deleteAnnouncement, deleteBanner, deleteDict, deleteSensitiveWord,
  getDicts, getManageAnnouncements, getManageBanners, getManageComments, getManageDicts,
  getManageFeedback, getManageReports, getSensitiveWords, getBackups, handleReport,
  replyFeedback, saveAnnouncement, saveBanner, saveDict, saveSensitiveWord, triggerBackup,
} from '@/api/v14'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const canAdmin = computed(() => userStore.roleCode === 'ADMIN')
const opsTabs = ['comments', 'reports', 'announcements', 'banners', 'sensitive', 'dicts', 'feedback', 'backups']
const activeTab = ref(opsTabs.includes(String(route.query.tab || '')) ? String(route.query.tab) : 'comments')
const loading = ref(false)
const commentStatus = ref(['pending', 'approved', 'rejected', ''].includes(String(route.query.status ?? 'pending')) ? String(route.query.status ?? 'pending') : 'pending')
const comments = ref([]); const reports = ref([]); const announcements = ref([]); const banners = ref([])
const words = ref([]); const dicts = ref([]); const feedbackList = ref([]); const backups = ref([]); const typeDicts = ref([])
const backupLoading = ref(false)
const commentDetailVisible = ref(false); const commentDetail = ref(null)
const expandedCommentIds = ref(new Set())
const reportVisible = ref(false); const reportTarget = ref(null); const reportForm = reactive({ action:'DELETE_CONTENT', handleResult:'' })
const announcementPreviewVisible = ref(false); const announcementPreview = ref(null)
const announcementVisible = ref(false); const announcementForm = reactive({ id:null, title:'', content:'', announcementType:'NOTICE', priority:'normal', status:2, publishTime:'' })
const bannerPreviewVisible = ref(false); const bannerPreview = ref(null)
const bannerVisible = ref(false); const bannerForm = reactive({ id:null, newsId:82, title:'', subtitle:'', imageUrl:'', sourceName:'', sortOrder:1, status:1 })
const wordVisible = ref(false); const wordForm = reactive({ id:null, word:'', category:'general', level:'medium', replacement:'', status:1 })
const wordDetailVisible = ref(false); const wordDetail = ref(null)
const dictVisible = ref(false); const dictForm = reactive({ id:null, dictType:'', dictLabel:'', dictValue:'', themeColor:'#2563eb', sortOrder:1, status:1, remark:'' })
const dictDetailVisible = ref(false); const dictDetail = ref(null)
const feedbackVisible = ref(false); const feedbackTarget = ref(null); const replyForm = reactive({ replyContent:'', status:'replied' })
const backupDetailVisible = ref(false); const backupTarget = ref(null)

function fmt(value) { return value ? String(value).replace('T',' ').slice(0,16) : '-' }
function statusText(s) { return { pending:'待审核', approved:'已通过', rejected:'已驳回' }[s] || s }
function statusTag(s) { return { pending:'warning', approved:'success', rejected:'danger' }[s] || 'info' }
function reportTargetText(t) { return { NEWS:'新闻', COMMENT:'评论' }[t] || t }
function reportReasonText(t) { return { FALSE:'虚假信息', COPY:'侵权抄袭', ABUSE:'辱骂攻击', OTHER:'其他' }[t] || t }
function reportStatus(s) { return { pending:'待处理', processing:'处理中', resolved:'已处理', rejected:'不受理' }[s] || s }
function reportTag(s) { return { pending:'danger', processing:'warning', resolved:'success', rejected:'info' }[s] || 'info' }
function feedbackTypeText(t) { return { SUGGESTION:'功能建议', BUG:'故障反馈', CONTENT:'内容问题', OTHER:'其他' }[t] || t }
function feedbackStatus(s) { return { pending:'待处理', processing:'处理中', replied:'已回复', closed:'已关闭' }[s] || s }
function feedbackTag(s) { return { pending:'warning', processing:'primary', replied:'success', closed:'info' }[s] || 'info' }
function announcementTypeText(t) { return { NOTICE:'通知', MAINTENANCE:'维护', ACTIVITY:'活动', POLICY:'制度' }[t] || t }
function announcementStatusText(s) { return { 1:'已发布', 0:'已下线', 2:'草稿' }[s] || s }
function announcementStatusTag(s) { return { 1:'success', 0:'info', 2:'warning' }[s] || 'info' }
function wordLevelText(l) { return l === 'high' ? '拦截' : '提示' }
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

function syncOperationsQuery() {
  const query = { ...route.query, tab: activeTab.value }
  if (activeTab.value === 'comments') query.status = commentStatus.value
  else delete query.status
  router.replace({ path: '/admin/operations', query })
}
function handleTabChange() { syncOperationsQuery(); loadActive() }
function handleCommentStatusChange() { syncOperationsQuery(); loadComments() }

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

function openCommentDetail(row) { commentDetail.value = row; commentDetailVisible.value = true }
function isCommentExpanded(row) { return expandedCommentIds.value.has(Number(row.id)) }
function toggleExpandedComment(row) {
  const next = new Set(expandedCommentIds.value)
  const id = Number(row.id)
  if (next.has(id)) next.delete(id)
  else next.add(id)
  expandedCommentIds.value = next
}
function commentRowClass({ row }) { return isCommentExpanded(row) ? 'comment-expanded-row' : '' }
function jumpToNews(row) { if (!row?.newsId) return; router.push({ path: `/news/${row.newsId}`, query: { commentId: row.id } }) }
function jumpToBannerNews(row) { if (!row?.newsId) return; bannerPreviewVisible.value = false; router.push(`/news/${row.newsId}`) }
function jumpToComment() { if (!commentDetail.value) return; commentDetailVisible.value = false; router.push({ path:`/news/${commentDetail.value.newsId}`, query:{ commentId:commentDetail.value.id } }) }
async function applyCommentAudit(row, status) { try { await auditCommentApi(row.id, status); ElMessage.success('评论状态已更新，前台展示同步生效'); await loadComments() } catch (e) { ElMessage.error(e.response?.data?.message || '操作失败') } }

function openReport(row) { reportTarget.value = row; Object.assign(reportForm, { action:'DELETE_CONTENT', handleResult:'' }); reportVisible.value = true }
async function submitReportHandle() {
  if (!reportForm.handleResult.trim()) return ElMessage.warning('请填写处理意见')
  const actionStatus = { DELETE_CONTENT:'resolved', WARN_USER:'resolved', REJECT_REPORT:'rejected' }[reportForm.action] || 'resolved'
  try { await handleReport(reportTarget.value.id, { action:reportForm.action, status:actionStatus, handleResult:reportForm.handleResult.trim() }); reportVisible.value=false; ElMessage.success('举报已处理并通知举报人'); await loadReports() }
  catch (e) { ElMessage.error(e.response?.data?.message || '处理失败') }
}

function openAnnouncementPreview(row) { announcementPreview.value = row; announcementPreviewVisible.value = true }
function openAnnouncement(row) { Object.assign(announcementForm, row ? { ...row } : { id:null, title:'', content:'', announcementType:'NOTICE', priority:'normal', status:2, publishTime:'' }); announcementVisible.value = true }
async function saveAnnouncementForm() { if (!announcementForm.title.trim() || !announcementForm.content.trim()) return ElMessage.warning('请填写公告标题和完整正文'); try { await saveAnnouncement(announcementForm.id, announcementForm); announcementVisible.value=false; ElMessage.success('公告已保存'); await loadAnnouncements() } catch (e) { ElMessage.error(e.response?.data?.message || '保存失败') } }
async function removeAnnouncement(id) { await ElMessageBox.confirm('确认删除该公告？','提示'); try { await deleteAnnouncement(id); ElMessage.success('已删除'); await loadAnnouncements() } catch (e) { if (e !== 'cancel') ElMessage.error('删除失败') } }

function openBannerPreview(row) { bannerPreview.value = row; bannerPreviewVisible.value = true }
function openBanner(row) { Object.assign(bannerForm, row ? { ...row } : { id:null, newsId:82, title:'', subtitle:'', imageUrl:'', sourceName:'', sortOrder:1, status:1 }); bannerVisible.value = true }
async function saveBannerForm() { try { await saveBanner(bannerForm.id, bannerForm); bannerVisible.value=false; ElMessage.success('轮播已保存'); await loadBanners() } catch (e) { ElMessage.error(e.response?.data?.message || '保存失败') } }
async function removeBanner(id) { await ElMessageBox.confirm('确认删除该轮播？','提示'); try { await deleteBanner(id); ElMessage.success('已删除'); await loadBanners() } catch (e) { if (e !== 'cancel') ElMessage.error('删除失败') } }

function openWord(row) { Object.assign(wordForm, row ? { ...row } : { id:null, word:'', category:'general', level:'medium', replacement:'', status:1 }); wordVisible.value = true }
function openWordDetail(row) { wordDetail.value = row; wordDetailVisible.value = true }
function editFromWordDetail() { const row = wordDetail.value; wordDetailVisible.value = false; if (row) openWord(row) }
async function saveWordForm() { try { await saveSensitiveWord(wordForm.id, wordForm); wordVisible.value=false; ElMessage.success('敏感词已保存'); await loadWords() } catch (e) { ElMessage.error(e.response?.data?.message || '保存失败') } }
async function toggleWordStatus(row, value) { try { await saveSensitiveWord(row.id, { ...row, status:value }); row.status = value; ElMessage.success(value === 1 ? '词条已启用' : '词条已停用') } catch (e) { ElMessage.error(e.response?.data?.message || '状态更新失败') } }
async function removeWord(id) { await ElMessageBox.confirm('确认删除该词条？','提示'); try { await deleteSensitiveWord(id); ElMessage.success('已删除'); await loadWords() } catch (e) { if (e !== 'cancel') ElMessage.error('删除失败') } }

function openDict(row) { Object.assign(dictForm, row ? { ...row } : { id:null, dictType:'', dictLabel:'', dictValue:'', themeColor:'#2563eb', sortOrder:1, status:1, remark:'' }); dictVisible.value = true }
function openDictDetail(row) { dictDetail.value = row; dictDetailVisible.value = true }
function editFromDictDetail() { const row = dictDetail.value; dictDetailVisible.value = false; if (row) openDict(row) }
async function saveDictForm() { try { await saveDict(dictForm.id, dictForm); dictVisible.value=false; ElMessage.success('字典已保存'); await loadDicts() } catch (e) { ElMessage.error(e.response?.data?.message || '保存失败') } }
async function removeDict(id) { await ElMessageBox.confirm('确认删除该字典项？','提示'); try { await deleteDict(id); ElMessage.success('已删除'); await loadDicts() } catch (e) { if (e !== 'cancel') ElMessage.error('删除失败') } }

function openReply(row) { feedbackTarget.value = row; Object.assign(replyForm, { replyContent:row.replyContent || '', status:row.status === 'pending' ? 'replied' : row.status }); feedbackVisible.value = true }
async function submitReply() { if (!replyForm.replyContent.trim()) return ElMessage.warning('请填写回复内容'); try { await replyFeedback(feedbackTarget.value.id, replyForm); feedbackVisible.value=false; ElMessage.success('回复已发送并通知用户'); await loadFeedback() } catch (e) { ElMessage.error(e.response?.data?.message || '回复失败') } }

function openBackupDetail(row) { backupTarget.value = row; backupDetailVisible.value = true }
async function runBackup() { backupLoading.value = true; try { const res = await triggerBackup('v1.5.2 运营中心手动备份'); ElMessage.success(`备份已生成：${res.result?.backupName || ''}`); await loadBackups() } catch (e) { ElMessage.error(e.response?.data?.message || '备份失败') } finally { backupLoading.value = false } }

onMounted(async () => { try { const res = await getDicts('announcement_type'); typeDicts.value = res.result || [] } catch (e) {} await loadActive() })
</script>

<style scoped>
.ops-page { min-height: 500px; }
.page-intro { margin-bottom: 14px; padding: 18px 20px; border-radius: 12px; display: flex; align-items: center; justify-content: space-between; gap: 14px; color: #fff; background: linear-gradient(115deg,#0b2d57,#1d4ed8 70%,#6d28d9); }
.page-intro h2 { margin: 0 0 4px; font-size: 20px; } .page-intro p { margin: 0; color: rgba(255,255,255,.72); font-size: 12px; }
.intro-badges { display: flex; gap: 7px; } .intro-badges span { padding: 5px 9px; border-radius: 6px; background: rgba(255,255,255,.13); font-size: 10px; white-space: nowrap; }
.ops-tabs { padding: 6px 14px 16px; border-radius: 11px; background: #fff; border: 1px solid #dbe4ef; }
.tab-toolbar { margin-bottom: 11px; display: flex; align-items: center; gap: 10px; }
.hint { color: #7b8798; font-size: 11px; } .tab-toolbar > .el-button:last-child { margin-left: auto; }
.banner-thumb { width: 80px; height: 45px; object-fit: cover; border-radius: 5px; display: block; }
.detail-stack { display: flex; flex-direction: column; gap: 11px; }
.detail-badges { display: flex; flex-wrap: wrap; align-items: center; gap: 7px 12px; color: #64748b; font-size: 11px; }
.detail-quote { padding: 11px 12px; border-radius: 8px; background: #f8fafc; border-left: 3px solid #3b82f6; }
.detail-quote label { display: block; margin-bottom: 5px; color: #2563eb; font-size: 10px; font-weight: 800; }
.detail-quote strong { display: block; color: #27384f; font-size: 13px; margin-bottom: 5px; }
.detail-quote p { margin: 0; color: #475569; font-size: 13px; line-height: 1.75; white-space: pre-wrap; } .detail-quote small { display: block; margin-top: 5px; color: #94a3b8; font-size: 10px; }
.detail-quote p.full-text { max-height: 190px; overflow-y: auto; }
.detail-meta-grid { display: grid; grid-template-columns: repeat(3,minmax(0,1fr)); gap: 8px; }
.detail-meta-grid > div { padding: 8px 9px; border: 1px solid #e2e8f0; border-radius: 7px; }
.detail-meta-grid span { display: block; color: #94a3b8; font-size: 9px; } .detail-meta-grid strong { display: block; margin-top: 2px; color: #334155; font-size: 11px; }
.detail-reply { padding: 10px 11px; border-radius: 8px; background: #ecfdf5; border-left: 3px solid #10b981; } .detail-reply label { color: #047857; font-size: 10px; font-weight: 800; } .detail-reply p { margin: 4px 0; color: #365b50; font-size: 12px; line-height: 1.65; } .detail-reply small { color: #7ca99b; font-size: 9px; }
.announcement-preview .detail-badges { margin-bottom: 10px; } .announcement-preview h3 { margin: 8px 0 13px; color: #172b45; font-size: 19px; line-height: 1.45; }
.announcement-body p { margin: 0 0 11px; color: #334155; font-size: 13px; line-height: 1.9; text-indent: 2em; }
.banner-preview img { width: 100%; max-height: 280px; object-fit: cover; border-radius: 8px; } .banner-preview h3 { margin: 12px 0 5px; color: #172b45; } .banner-preview p { margin: 0 0 11px; color: #64748b; font-size: 12px; line-height: 1.65; }
.path-text { word-break: break-all; font-family: Consolas, monospace; }
.ops-news-link, .plain-title-link { max-width: 100%; padding: 0 0 2px; border: 0; background-color: transparent; background-image: linear-gradient(currentColor, currentColor); background-repeat: no-repeat; background-position: 0 100%; background-size: 0 1px; color: inherit; font: inherit; font-weight: inherit; line-height: 1.55; text-align: left; cursor: pointer; transition: color .18s, background-size .18s; }
.ops-news-link:hover, .plain-title-link:hover { color: #475569; background-size: 100% 1px; }
.banner-news-entry { margin-top: 10px; padding: 9px 11px; border-radius: 8px; background: #f8fafc; display: flex; align-items: center; justify-content: space-between; gap: 10px; color: #64748b; font-size: 11px; }
.dict-color-dot { display: inline-block; width: 12px; height: 12px; margin-right: 7px; border-radius: 4px; vertical-align: -2px; }
.comment-expand-cell { cursor: pointer; }
.comment-expand-cell span { display: block; white-space: pre-wrap; word-break: break-word; }
.comment-expand-cell span.clamped { display: -webkit-box; -webkit-box-orient: vertical; -webkit-line-clamp: 2; overflow: hidden; }
.comment-expand-cell button { margin-top: 4px; padding: 0; border: 0; background: transparent; color: #2563eb; font-size: 11px; font-weight: 600; cursor: pointer; }
.comment-expand-cell.expanded { padding: 7px 9px; border-radius: 7px; background: #eff6ff; }
.ops-tabs :deep(.comment-expanded-row td.el-table__cell) { background: #f8fbff; }
@media (max-width: 760px) { .page-intro { flex-direction: column; align-items: flex-start; } .detail-meta-grid { grid-template-columns: 1fr; } }
</style>

<template>
  <FrontLayout>
    <div class="profile-page">
      <div class="page-header">
        <div>
          <h2 class="page-title">个人中心</h2>
          <p class="page-desc">{{ roleDescription }}</p>
        </div>
        <div class="header-tags">
          <el-tag type="info" effect="plain">v1.5.2</el-tag>
          <el-tag type="primary" effect="plain">{{ roleName }}</el-tag>
        </div>
      </div>

      <el-alert
        v-if="errorMessage"
        :title="`加载失败：${errorMessage}`"
        type="error"
        show-icon
        :closable="false"
        class="error-alert"
      >
        <template #default>
          <el-button link type="primary" @click="loadProfile">重新加载</el-button>
        </template>
      </el-alert>

      <div v-loading="profileLoading" class="profile-shell">
        <aside class="profile-sidebar">
          <div class="sidebar-user">
            <img :src="avatarUrl" class="sidebar-avatar" alt="用户头像" />
            <div class="sidebar-user-info">
              <div class="sidebar-name">{{ profile?.realName || profile?.username || '-' }}</div>
              <div class="sidebar-role">{{ roleName }}</div>
            </div>
          </div>
          <el-menu :default-active="activeMenu" class="profile-menu" @select="handleMenuSelect">
            <el-menu-item v-for="item in menus" :key="item.key" :index="item.key">
              <span class="menu-item-label">{{ item.label }}</span>
              <span v-if="item.key === 'notifications' && unreadCount > 0" class="menu-unread-pill">{{ unreadBadgeText }}</span>
            </el-menu-item>
          </el-menu>
        </aside>

        <main class="profile-main" v-loading="sectionLoading">
          <el-alert
            v-if="sectionError"
            :title="sectionError"
            type="error"
            show-icon
            :closable="false"
            class="section-error"
          >
            <template #default>
              <el-button link type="primary" @click="loadSection(activeMenu)">重试</el-button>
            </template>
          </el-alert>

          <!-- 个人信息 -->
          <section v-if="activeMenu === 'info'" class="section-block">
            <div class="section-head">
              <h3>个人信息</h3>
              <el-tag :type="Number(profile?.accountStatus) === 1 ? 'success' : 'danger'" effect="plain">
                账号{{ accountStatusText }}
              </el-tag>
            </div>
            <el-card shadow="never" class="profile-card">
              <div class="info-top">
                <img :src="formAvatarUrl" class="info-avatar" alt="用户头像" />
                <div class="info-brief">
                  <h4>{{ profile?.realName || profile?.username || '-' }}</h4>
                  <p>{{ roleDescription }}</p>
                </div>
                <el-tag type="primary" effect="plain">{{ profile?.roleCode || '-' }}</el-tag>
              </div>

              <el-descriptions :column="2" border class="info-descriptions">
                <el-descriptions-item label="用户名">{{ profile?.username || '-' }}</el-descriptions-item>
                <el-descriptions-item label="昵称">{{ profile?.realName || '-' }}</el-descriptions-item>
                <el-descriptions-item label="角色">{{ roleName }}</el-descriptions-item>
                <el-descriptions-item label="所属部门/方向">{{ profile?.department || '-' }}</el-descriptions-item>
                <el-descriptions-item label="联系方式">{{ profile?.contact || '-' }}</el-descriptions-item>
                <el-descriptions-item label="注册时间">{{ formatTime(profile?.createTime) }}</el-descriptions-item>
                <el-descriptions-item label="最近登录">{{ formatTime(profile?.lastLoginTime) }}</el-descriptions-item>
                <el-descriptions-item label="账号状态">
                  <el-tag :type="Number(profile?.accountStatus) === 1 ? 'success' : 'danger'" size="small" effect="plain">
                    {{ accountStatusText }}
                  </el-tag>
                </el-descriptions-item>
                <el-descriptions-item label="个人简介" :span="2">{{ profile?.bio || '暂无个人简介' }}</el-descriptions-item>
              </el-descriptions>

              <el-divider content-position="left">编辑个人资料</el-divider>
              <el-form label-width="110px" class="profile-form" @submit.prevent>
                <el-form-item label="头像地址">
                  <el-input
                    v-model="profileForm.avatar"
                    placeholder="/images/avatar-default.svg"
                    maxlength="255"
                    style="max-width: 520px"
                  >
                    <template #append>
                      <el-button @click="resetAvatar">恢复默认</el-button>
                    </template>
                  </el-input>
                  <div class="form-tip">默认头像为 <code>/images/avatar-default.svg</code>，可填写本地图片路径或可访问的图片地址。</div>
                </el-form-item>
                <el-form-item label="昵称">
                  <el-input v-model="profileForm.realName" maxlength="64" placeholder="请输入昵称" style="max-width: 520px" />
                </el-form-item>
                <el-form-item label="所属部门/方向">
                  <el-input v-model="profileForm.department" maxlength="128" placeholder="如：新闻编辑部 / 时政与国际" style="max-width: 520px" />
                </el-form-item>
                <el-form-item label="联系方式">
                  <el-input v-model="profileForm.contact" maxlength="128" placeholder="邮箱或工作电话" style="max-width: 520px" />
                </el-form-item>
                <el-form-item label="个人简介">
                  <el-input
                    v-model="profileForm.bio"
                    type="textarea"
                    :rows="3"
                    maxlength="500"
                    show-word-limit
                    placeholder="介绍你的职责、关注方向或工作重点"
                    style="max-width: 720px"
                  />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" :loading="profileSaving" @click="saveProfile">保存个人信息</el-button>
                </el-form-item>
              </el-form>
            </el-card>
          </section>

          <!-- 观看历史 -->
          <section v-if="activeMenu === 'history'" class="section-block">
            <div class="section-head">
              <h3>观看历史</h3>
              <div>
                <span class="section-count">{{ history.length }} 条</span>
                <el-button size="small" :disabled="!history.length" @click="clearHistory">
                  清空历史
                </el-button>
              </div>
            </div>
            <el-card shadow="never" class="profile-card">
              <el-empty v-if="!history.length" description="还没有浏览记录，去读几条新闻吧">
                <el-button type="primary" @click="router.push('/news')">去浏览新闻</el-button>
              </el-empty>
              <div v-else class="history-list">
                <div
                  v-for="item in history"
                  :key="`${item.targetType}-${item.targetId}`"
                  class="history-item"
                  @click="goRoute(item.route)"
                >
                  <img :src="versionedImage(item.coverImage || FALLBACK_IMAGE)" :alt="item.title" @error="imageFallback" />
                  <div class="history-body">
                    <div class="history-head">
                      <el-tag size="small" effect="plain">{{ item.targetType === 'NEWS' ? '新闻' : '事件' }}</el-tag>
                      <h4>{{ item.title }}</h4>
                    </div>
                    <p>{{ item.summary || '暂无摘要' }}</p>
                    <span>{{ item.subtitle || '-' }} · {{ formatTime(item.viewTime) }}</span>
                  </div>
                </div>
              </div>
            </el-card>
          </section>

          <!-- 我的关注 -->
          <section v-if="activeMenu === 'follows'" class="section-block">
            <div class="section-head">
              <h3>{{ roleCode === 'USER' ? '我的关注新闻' : '我的关注' }}</h3>
              <span class="section-count">共 {{ follows.length }} 个</span>
            </div>
            <el-alert
              v-if="roleCode === 'ANALYST'"
              type="info"
              :closable="false"
              show-icon
              class="follow-tip"
              title="特别关注使用红色爱心标注并排在前面；普通关注使用灰色空心爱心，点击爱心可切换。"
            />
            <el-card shadow="never" class="profile-card">
              <el-empty v-if="!follows.length" description="还没有关注对象">
                <el-button type="primary" @click="router.push('/news')">去浏览新闻</el-button>
              </el-empty>
              <div v-else class="follow-list">
                <div
                  v-for="item in follows"
                  :key="item.id"
                  class="follow-item"
                  :class="{ special: item.special }"
                  @click="openFollow(item)"
                >
                  <img :src="versionedImage(item.coverImage || FALLBACK_IMAGE)" :alt="item.title" @error="imageFallback" />
                  <div class="follow-body">
                    <div class="follow-head">
                      <div class="follow-title-wrap">
                        <el-tag size="small" effect="plain">{{ followTypeText(item.targetType) }}</el-tag>
                        <h4>{{ item.title }}</h4>
                        <el-tag v-if="item.newActivity" type="danger" size="small" effect="dark">有新动态</el-tag>
                      </div>
                      <div class="follow-actions">
                        <button
                          v-if="roleCode === 'ANALYST'"
                          class="heart-btn"
                          :class="{ special: item.special }"
                          type="button"
                          @click.stop="toggleFollowSpecial(item)"
                        >
                          {{ item.special ? '♥' : '♡' }}
                        </button>
                        <el-button size="small" link type="danger" @click.stop="removeFollow(item)">
                          取消关注
                        </el-button>
                      </div>
                    </div>
                    <p>{{ item.summary || '暂无摘要' }}</p>
                    <span class="follow-meta">
                      {{ item.subtitle || '-' }} · 最新动态 {{ formatTime(item.latestActivityTime) }}
                    </span>
                  </div>
                </div>
              </div>
            </el-card>
          </section>

          <!-- 我的收藏事件 -->
          <section v-if="activeMenu === 'favorites'" class="section-block">
            <div class="section-head">
              <h3>我的收藏事件</h3>
              <span class="section-count">共 {{ profile?.favorites?.length || 0 }} 个</span>
            </div>
            <el-card shadow="never" class="profile-card">
              <el-empty v-if="!profile?.favorites?.length" description="还没有收藏任何事件">
                <el-button type="primary" @click="router.push('/events')">去看看事件</el-button>
              </el-empty>
              <div v-else class="favorite-grid">
                <el-card
                  v-for="item in profile.favorites"
                  :key="item.id"
                  shadow="hover"
                  class="favorite-card"
                >
                  <img
                    v-if="item.coverImage"
                    :src="versionedImage(item.coverImage || FALLBACK_IMAGE)"
                    :alt="item.eventName"
                    class="favorite-cover"
                    @error="imageFallback"
                  />
                  <div class="favorite-body">
                    <div class="favorite-head">
                      <h4 @click="router.push(`/events/${item.id}`)">{{ item.eventName }}</h4>
                      <el-tag :type="focusTagType(item.focusLevel)" size="small" effect="plain">
                        {{ focusText(item.focusLevel) }}
                      </el-tag>
                    </div>
                    <div class="favorite-meta">
                      <span>{{ item.eventType || '-' }}</span>
                      <span>{{ item.region || '-' }}</span>
                      <span>{{ eventStatusText(item.status) }}</span>
                    </div>
                    <p class="favorite-progress">{{ item.latestProgress || '暂无最新进展' }}</p>
                    <div v-if="item.latestNews" class="latest-news">
                      <div class="latest-label">最新动态</div>
                      <div class="latest-title" @click="goNews(item.latestNews.id)">
                        {{ item.latestNews.title }}
                      </div>
                      <span>{{ item.latestNews.sourceName || '-' }} · {{ formatTime(item.latestNews.publishTime) }}</span>
                    </div>
                    <div class="favorite-actions">
                      <el-button size="small" @click="router.push(`/events/${item.id}`)">查看事件</el-button>
                      <el-button
                        v-if="roleCode === 'ANALYST'"
                        size="small"
                        type="danger"
                        plain
                        @click="setFavoriteSpecial(item)"
                      >
                        ♥ 设为特别关注
                      </el-button>
                      <el-button
                        size="small"
                        type="danger"
                        plain
                        @click="cancelFavorite(item)"
                      >
                        取消收藏
                      </el-button>
                    </div>
                  </div>
                </el-card>
              </div>
            </el-card>
          </section>

          <!-- USER 推荐新闻 -->
          <section v-if="activeMenu === 'recommend'" class="section-block">
            <div class="section-head">
              <h3>按关注分类推荐新闻</h3>
              <span class="section-count">与我的关注、收藏事件联动</span>
            </div>
            <el-card shadow="never" class="profile-card">
              <el-empty
                v-if="!profile?.recommendedNews?.length"
                description="关注分类或事件后，这里会出现相关推荐"
              />
              <div v-else class="recommend-grid">
                <el-card
                  v-for="item in profile.recommendedNews"
                  :key="item.id"
                  shadow="hover"
                  class="recommend-card"
                  @click="goNews(item.id)"
                >
                  <img :src="versionedImage(item.coverImage || FALLBACK_IMAGE)" :alt="item.title" @error="imageFallback" />
                  <div class="recommend-body">
                    <div class="recommend-meta">
                      <el-tag size="small" effect="plain">{{ item.categoryName || '-' }}</el-tag>
                      <span>{{ item.sourceName || '-' }}</span>
                    </div>
                    <h4>{{ item.title }}</h4>
                    <p>{{ item.summary || '暂无摘要' }}</p>
                    <span>{{ formatTime(item.publishTime) }}</span>
                  </div>
                </el-card>
              </div>
            </el-card>
          </section>

          <!-- EDITOR 我的稿件 -->
          <section v-if="activeMenu === 'works'" class="section-block">
            <div class="section-head">
              <h3>我的稿件</h3>
              <el-button size="small" type="primary" @click="router.push('/admin/news?create=1')">新建新闻</el-button>
            </div>
            <el-card shadow="never" class="profile-card">
              <el-tabs v-model="workTab">
                <el-tab-pane
                  v-for="tab in workTabs"
                  :key="tab.status"
                  :name="tab.status"
                  :label="`${tab.label} (${(editorWorks[tab.status] || []).length})`"
                />
              </el-tabs>
              <el-table :data="editorWorks[workTab] || []" border stripe class="work-table" @row-click="openWorkPreview">
                <el-table-column prop="id" label="ID" width="70" />
                <el-table-column label="标题" min-width="280">
                  <template #default="{ row }">
                    <button type="button" class="work-title-link" @click.stop="openWorkPreview(row)">{{ row.title }}</button>
                  </template>
                </el-table-column>
                <el-table-column prop="categoryName" label="分类" width="90" />
                <el-table-column label="事件" min-width="170">
                  <template #default="{ row }"><ExpandableText :text="row.eventName || '未关联事件'" :lines="1" :threshold="16" /></template>
                </el-table-column>
                <el-table-column label="状态" width="90">
                  <template #default="{ row }">
                    <el-tag :type="workStatusType(row.status)" size="small" effect="plain">
                      {{ workStatusText(row.status) }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="更新时间" width="170">
                  <template #default="{ row }">{{ formatTime(row.updateTime) }}</template>
                </el-table-column>
                <el-table-column label="操作" width="120" fixed="right">
                  <template #default="{ row }">
                    <el-button
                      v-if="['draft', 'rejected'].includes(row.status)"
                      size="small"
                      type="primary"
                      plain
                      @click.stop="router.push({ path: '/admin/news', query: { edit: row.id } })"
                    >
                      编辑/重提
                    </el-button>
                    <el-button v-else size="small" @click.stop="goNews(row.id)">查看</el-button>
                  </template>
                </el-table-column>
                <template #empty>
                  <el-empty :description="sectionLoading ? '正在加载...' : '暂无稿件'" />
                </template>
              </el-table>
            </el-card>
          </section>

          <!-- EDITOR 导入记录 -->
          <section v-if="activeMenu === 'imports'" class="section-block">
            <div class="section-head">
              <h3>我的导入记录</h3>
              <el-button size="small" @click="loadEditorImports">刷新</el-button>
            </div>
            <el-card shadow="never" class="profile-card">
              <el-table :data="editorImports" border stripe>
                <el-table-column label="导入时间" width="150">
                  <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
                </el-table-column>
                <el-table-column label="文件名" min-width="220"><template #default="{ row }"><ExpandableText :text="row.fileName" :lines="2" :threshold="26" /></template></el-table-column>
                <el-table-column label="总数/成功/失败" width="125" align="center">
                  <template #default="{ row }">
                    <span>{{ row.totalRows }} / {{ row.importedRows }} / {{ row.failedRows }}</span>
                  </template>
                </el-table-column>
                <el-table-column prop="operatorName" label="操作人" width="100" />
                <el-table-column label="失败原因摘要" min-width="220">
                  <template #default="{ row }">
                    <span class="failure-summary">{{ row.failureSummary || '—' }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="报告" width="80" fixed="right">
                  <template #default="{ row }">
                    <el-button size="small" type="primary" link @click="openImportReport(row)">
                      查看报告
                    </el-button>
                  </template>
                </el-table-column>
                <template #empty>
                  <el-empty description="暂无导入记录" />
                </template>
              </el-table>
            </el-card>
          </section>

          <!-- EDITOR 采编统计 -->
          <section v-if="activeMenu === 'editorStats'" class="section-block">
            <div class="section-head">
              <h3>个人采编统计</h3>
            </div>
            <div class="stat-grid">
              <div class="stat-box"><span>本月发稿</span><strong>{{ editorStats.monthPublishedCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>累计发稿</span><strong>{{ editorStats.totalPublishedCount ?? editorStats.publishedCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>通过率</span><strong>{{ editorStats.approvalRate ?? 0 }}%</strong></div>
              <div class="stat-box"><span>被驳回次数</span><strong>{{ editorStats.reviewRejectCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>导入总条数</span><strong>{{ editorStats.importedTotalCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>草稿数</span><strong>{{ editorStats.draftCount ?? 0 }}</strong></div>
            </div>
            <el-card shadow="never" class="profile-card">
              <template #header><span class="card-title">各分类发稿分布</span></template>
              <MiniBarChart :data="editorStats.categoryDistribution || []" :height="Math.max(220, (editorStats.categoryDistribution || []).length * 42)" color="#2e75b6" />
            </el-card>
            <div class="chart-grid">
              <el-card shadow="never" class="profile-card">
                <template #header><span class="card-title">近 7 天发稿趋势</span></template>
                <MiniTrendChart :data="editorStats.trend || []" :height="240" />
              </el-card>
              <el-card shadow="never" class="profile-card">
                <template #header><span class="card-title">近 30 天发稿趋势</span></template>
                <MiniTrendChart :data="editorStats.trend30 || []" :height="240" />
              </el-card>
            </div>
          </section>

          <!-- REVIEWER 我的待办 -->
          <section v-if="activeMenu === 'todo'" class="section-block">
            <div class="section-head">
              <h3>我的待办</h3>
              <span class="section-count">待审核 {{ reviewPending.length }} 条 · 需复核 {{ reviewRecheck.length }} 条</span>
            </div>
            <el-card shadow="never" class="profile-card todo-card">
              <template #header><span class="card-title">待审核稿件</span></template>
              <el-empty v-if="!reviewPending.length" description="暂无待审核稿件" />
              <div v-else class="todo-list">
                <div
                  v-for="item in reviewPending"
                  :key="`pending-${item.id}`"
                  class="todo-item"
                >
                  <div class="todo-main">
                    <h4>{{ item.title }}</h4>
                    <p>{{ item.summary || '暂无摘要' }}</p>
                    <div class="todo-meta">
                      <span>{{ item.categoryName || '-' }}</span>
                      <span>提交人：{{ item.submitterName || '-' }}</span>
                      <span>提交：{{ formatTime(item.submitTime || item.updateTime) }}</span>
                      <span>等待：{{ formatWaiting(item.waitingHours) }}</span>
                      <el-tag :type="priorityTagType(item.priority)" size="small" effect="plain">
                        优先级：{{ item.priority || '-' }}
                      </el-tag>
                    </div>
                  </div>
                  <el-button size="small" type="primary" @click="goReview(item.id)">去审核</el-button>
                </div>
              </div>
            </el-card>
            <el-card shadow="never" class="profile-card todo-card">
              <template #header><span class="card-title">被退回需复核事项</span></template>
              <el-empty v-if="!reviewRecheck.length" description="暂无被退回后重新提交的稿件" />
              <div v-else class="todo-list">
                <div
                  v-for="item in reviewRecheck"
                  :key="`recheck-${item.id}`"
                  class="todo-item"
                >
                  <div class="todo-main">
                    <h4>{{ item.title }}</h4>
                    <p>{{ item.summary || '暂无摘要' }}</p>
                    <div class="todo-meta">
                      <span>{{ item.categoryName || '-' }}</span>
                      <span>提交人：{{ item.submitterName || '-' }}</span>
                      <span>提交：{{ formatTime(item.submitTime || item.updateTime) }}</span>
                      <span>等待：{{ formatWaiting(item.waitingHours) }}</span>
                      <el-tag :type="priorityTagType(item.priority)" size="small" effect="plain">
                        优先级：{{ item.priority || '-' }}
                      </el-tag>
                    </div>
                  </div>
                  <el-button size="small" type="warning" plain @click="goReview(item.id)">去复核</el-button>
                </div>
              </div>
            </el-card>
          </section>

          <!-- REVIEWER 审核记录 -->
          <section v-if="activeMenu === 'reviewRecords'" class="section-block">
            <div class="section-head">
              <h3>我的审核记录</h3>
              <span class="section-count">共 {{ reviewRecordPage.total }} 条</span>
            </div>
            <el-card shadow="never" class="profile-card">
              <div class="filter-bar">
                <el-select v-model="reviewRecordFilter.action" placeholder="审核结果" clearable style="width: 140px">
                  <el-option v-for="item in reviewActionOptions" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
                <el-date-picker
                  v-model="reviewRecordFilter.dateRange"
                  type="daterange"
                  value-format="YYYY-MM-DD"
                  start-placeholder="开始日期"
                  end-placeholder="结束日期"
                  style="width: 260px"
                />
                <el-button type="primary" @click="searchReviewRecords">查询</el-button>
                <el-button @click="resetReviewRecords">重置</el-button>
              </div>
              <ReviewTimeline :records="reviewRecords" show-news-title />
              <div class="pagination-bar">
                <el-pagination
                  v-model:current-page="reviewRecordPage.pageNum"
                  :page-size="reviewRecordPage.pageSize"
                  :total="reviewRecordPage.total"
                  layout="total, prev, pager, next"
                  background
                  @current-change="handleReviewRecordPageChange"
                />
              </div>
            </el-card>
          </section>

          <!-- REVIEWER 审核统计 -->
          <section v-if="activeMenu === 'reviewStats'" class="section-block">
            <div class="section-head"><h3>审核统计</h3></div>
            <div class="stat-grid">
              <div class="stat-box"><span>累计审核量</span><strong>{{ reviewStats.myTotalCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>本月审核量</span><strong>{{ reviewStats.monthTotalCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>通过率</span><strong>{{ reviewStats.approvalRate ?? reviewApprovalRate }}%</strong></div>
              <div class="stat-box"><span>驳回率</span><strong>{{ reviewStats.rejectRate ?? 0 }}%</strong></div>
              <div class="stat-box"><span>平均审核时长</span><strong>{{ reviewStats.averageReviewHours ?? 0 }} 小时</strong></div>
              <div class="stat-box"><span>待审核</span><strong>{{ reviewStats.pendingCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>需复核</span><strong>{{ reviewStats.recheckCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>我的通过</span><strong>{{ reviewStats.myApproveCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>我的驳回</span><strong>{{ reviewStats.myRejectCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>我的下线</span><strong>{{ reviewStats.myOfflineCount ?? 0 }}</strong></div>
            </div>
            <el-card shadow="never" class="profile-card">
              <template #header><span class="card-title">各分类审核分布</span></template>
              <MiniBarChart :data="reviewStats.categoryDistribution || []" :height="Math.max(220, (reviewStats.categoryDistribution || []).length * 42)" color="#548235" />
            </el-card>
            <div class="chart-grid">
              <el-card shadow="never" class="profile-card">
                <template #header><span class="card-title">近 7 天审核趋势</span></template>
                <MiniTrendChart :data="reviewStats.trend || []" :height="240" color="#548235" />
              </el-card>
              <el-card shadow="never" class="profile-card">
                <template #header><span class="card-title">近 30 天审核趋势</span></template>
                <MiniTrendChart :data="reviewStats.trend30 || []" :height="240" color="#548235" />
              </el-card>
            </div>
          </section>

          <!-- ADMIN 管理概览 -->
          <section v-if="activeMenu === 'adminOverview'" class="section-block">
            <div class="section-head"><h3>管理概览</h3></div>
            <div class="stat-grid">
              <div class="stat-box"><span>用户总数</span><strong>{{ adminOverview.userCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>新闻总数</span><strong>{{ adminOverview.newsCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>已发布新闻</span><strong>{{ adminOverview.publishedCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>事件数</span><strong>{{ adminOverview.eventCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>信源数</span><strong>{{ adminOverview.sourceCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>分类数</span><strong>{{ adminOverview.categoryCount ?? 0 }}</strong></div>
              <div class="stat-box warning"><span>待审核数量</span><strong>{{ adminOverview.pendingCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>近7天活跃用户</span><strong>{{ adminOverview.activeUserCount7 ?? 0 }}</strong></div>
              <div class="stat-box"><span>近30天活跃用户</span><strong>{{ adminOverview.activeUserCount30 ?? 0 }}</strong></div>
              <div class="stat-box"><span>日志量</span><strong>{{ adminOverview.logCount ?? 0 }}</strong></div>
            </div>
            <div class="chart-grid">
              <el-card shadow="never" class="profile-card">
                <template #header><span class="card-title">各角色用户分布</span></template>
                <MiniBarChart :data="adminOverview.roleDistribution || []" :height="240" color="#1f4e79" />
              </el-card>
              <el-card shadow="never" class="profile-card">
                <template #header><span class="card-title">新闻状态分布</span></template>
                <MiniBarChart :data="adminOverview.newsStatusDistribution || []" :height="240" color="#2e75b6" />
              </el-card>
            </div>
            <div class="chart-grid">
              <el-card shadow="never" class="profile-card">
                <template #header><span class="card-title">近 7 天新增新闻</span></template>
                <MiniTrendChart :data="adminOverview.newsTrend7 || []" :height="240" />
              </el-card>
              <el-card shadow="never" class="profile-card">
                <template #header><span class="card-title">近 30 天新增新闻</span></template>
                <MiniTrendChart :data="adminOverview.newsTrend30 || []" :height="240" />
              </el-card>
            </div>
            <el-card shadow="never" class="profile-card">
              <template #header><span class="card-title">管理入口</span></template>
              <div class="quick-links">
                <el-button @click="router.push('/admin/users')">用户管理</el-button>
                <el-button @click="router.push('/admin/sources')">信源管理</el-button>
                <el-button @click="router.push('/admin/tags')">标签管理</el-button>
                <el-button @click="router.push('/admin/categories')">分类管理</el-button>
                <el-button @click="router.push('/admin/logs')">操作日志</el-button>
                <el-button @click="router.push('/admin/dashboard')">后台概览</el-button>
              </div>
            </el-card>
          </section>

          <!-- ADMIN 操作记录 -->
          <section v-if="activeMenu === 'operations'" class="section-block">
            <div class="section-head">
              <h3>我的操作记录</h3>
              <span class="section-count">共 {{ logPage.total }} 条 · 仅当前管理员</span>
            </div>
            <el-card shadow="never" class="profile-card">
              <div class="filter-bar">
                <el-select v-model="logFilter.action" placeholder="操作类型" clearable style="width: 150px">
                  <el-option v-for="item in logActionOptions" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
                <el-date-picker
                  v-model="logFilter.dateRange"
                  type="daterange"
                  value-format="YYYY-MM-DD"
                  start-placeholder="开始日期"
                  end-placeholder="结束日期"
                  style="width: 260px"
                />
                <el-button type="primary" @click="searchAdminLogs">查询</el-button>
                <el-button @click="resetAdminLogs">重置</el-button>
              </div>
              <el-table :data="adminLogs" border stripe>
                <el-table-column label="操作时间" width="170">
                  <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
                </el-table-column>
                <el-table-column label="操作类型" width="130">
                  <template #default="{ row }">
                    <el-tag size="small" effect="plain">{{ logActionText(row.action) }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="操作对象" min-width="190"><template #default="{ row }"><ExpandableText :text="row.targetName" :lines="2" /></template></el-table-column>
                <el-table-column label="详情" min-width="240"><template #default="{ row }"><ExpandableText :text="row.detail" :lines="2" /></template></el-table-column>
                <el-table-column label="结果" width="90">
                  <template #default="{ row }">
                    <el-tag size="small" :type="row.result === '成功' ? 'success' : 'danger'" effect="plain">
                      {{ row.result || '成功' }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="ip" label="IP" width="140" />
                <template #empty>
                  <el-empty description="暂无操作记录" />
                </template>
              </el-table>
              <div class="pagination-bar">
                <el-pagination
                  v-model:current-page="logPage.pageNum"
                  :page-size="logPage.pageSize"
                  :total="logPage.total"
                  layout="total, prev, pager, next"
                  background
                  @current-change="handleAdminLogPageChange"
                />
              </div>
            </el-card>
          </section>

          <!-- ANALYST 研判统计 -->
          <section v-if="activeMenu === 'analystStats'" class="section-block">
            <div class="section-head"><h3>个人研判统计</h3></div>
            <div class="stat-grid">
              <div class="stat-box"><span>关注总数</span><strong>{{ analystStats.followTotalCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>特别关注数</span><strong>{{ analystStats.specialCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>关注事件数</span><strong>{{ analystStats.followedEventCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>关注主题数</span><strong>{{ analystStats.followedTopicCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>收藏事件数</span><strong>{{ analystStats.favoriteCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>本月查看</span><strong>{{ analystStats.monthViewCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>本月导出</span><strong>{{ analystStats.monthExportCount ?? 0 }}</strong></div>
              <div class="stat-box"><span>累计导出</span><strong>{{ analystStats.exportCount ?? 0 }}</strong></div>
            </div>
            <div class="chart-grid">
              <el-card shadow="never" class="profile-card">
                <template #header><span class="card-title">关注内容分类分布</span></template>
                <MiniBarChart :data="analystStats.followCategoryStats || []" :height="Math.max(220, (analystStats.followCategoryStats || []).length * 42)" color="#bf8f00" />
              </el-card>
              <el-card shadow="never" class="profile-card">
                <template #header><span class="card-title">关注类型分布</span></template>
                <MiniBarChart :data="analystStats.followTypeStats || []" :height="220" color="#2e75b6" />
              </el-card>
            </div>
            <div class="chart-grid">
              <el-card shadow="never" class="profile-card">
                <template #header><span class="card-title">近 7 天研判活跃趋势</span></template>
                <MiniTrendChart :data="analystStats.activityTrend7 || []" :height="240" color="#bf8f00" />
              </el-card>
              <el-card shadow="never" class="profile-card">
                <template #header><span class="card-title">近 30 天研判活跃趋势</span></template>
                <MiniTrendChart :data="analystStats.activityTrend30 || []" :height="240" color="#bf8f00" />
              </el-card>
            </div>
            <el-card shadow="never" class="profile-card">
              <template #header><span class="card-title">关注事件最新动态汇总</span></template>
              <el-empty v-if="!(analystStats.followEvents || []).length" description="暂无关注事件" />
              <div v-else class="follow-event-list">
                <div v-for="item in analystStats.followEvents || []" :key="item.id" class="follow-event-item" @click="openFollow(item)">
                  <img :src="versionedImage(item.coverImage || FALLBACK_IMAGE)" :alt="item.title" @error="imageFallback" />
                  <div class="follow-event-body">
                    <div class="follow-event-title">
                      <h4>{{ item.title }}</h4>
                      <el-tag v-if="item.special" type="danger" size="small" effect="plain">特别关注</el-tag>
                      <el-tag v-if="item.newActivity" type="danger" size="small" effect="dark">有新动态</el-tag>
                    </div>
                    <p>{{ item.summary || '暂无最新动态' }}</p>
                    <span>{{ item.subtitle || '-' }} · 最新动态 {{ formatTime(item.latestActivityTime) }}</span>
                  </div>
                </div>
              </div>
            </el-card>
          </section>

          <!-- 消息通知 -->
          <section v-if="activeMenu === 'notifications'" class="section-block">
            <div class="section-head">
              <h3>消息通知</h3>
              <div>
                <span class="section-count unread-count">未读 {{ unreadCount }} 条</span>
                <el-button size="small" :disabled="unreadCount === 0" @click="markAllRead">
                  全部标为已读
                </el-button>
              </div>
            </div>
            <el-card shadow="never" class="profile-card">
              <el-empty v-if="!notifications.list.length" description="暂无消息通知" />
              <div v-else class="notification-list">
                <div
                  v-for="item in notifications.list"
                  :key="item.id"
                  class="notification-item"
                  :class="{ unread: item.isRead === 0 }"
                >
                  <span class="unread-dot" v-if="item.isRead === 0"></span>
                  <div class="notification-body">
                    <div class="notification-head">
                      <div>
                        <el-tag size="small" effect="plain">{{ notificationTypeText(item.type) }}</el-tag>
                        <strong>{{ item.title }}</strong>
                      </div>
                      <span class="notification-time">{{ formatTime(item.createTime) }}</span>
                    </div>
                    <p>{{ item.content || '暂无内容' }}</p>
                    <div class="notification-actions">
                      <el-button
                        v-if="item.isRead === 0"
                        size="small"
                        link
                        type="primary"
                        @click="markNotificationRead(item)"
                      >
                        标为已读
                      </el-button>
                      <el-button
                        size="small"
                        link
                        type="primary"
                        @click="openNotification(item)"
                      >
                        查看详情
                      </el-button>
                    </div>
                  </div>
                </div>
              </div>
            </el-card>
          </section>

          <!-- 积分与等级 -->
          <section v-if="activeMenu === 'points'" class="section-block">
            <div class="section-head"><h3>积分与等级</h3><span class="section-count">登录、评论、点赞、收藏均可获得积分</span></div>
            <div class="points-hero">
              <div>
                <span class="points-eyebrow">MY POINTS</span>
                <div class="points-total">{{ pointsSummary.totalPoints ?? 0 }} <small>积分</small></div>
                <el-tag effect="dark" round>{{ pointsSummary.level || '新锐读者' }}</el-tag>
              </div>
              <div class="points-level-box">
                <div><span>当前等级</span><strong>{{ pointsSummary.level || '新锐读者' }}</strong></div>
                <div v-if="pointsSummary.nextLevelPoints" class="level-next">距离下一等级还需 {{ Math.max(0, pointsSummary.nextLevelPoints - (pointsSummary.totalPoints || 0)) }} 积分</div>
                <div v-else class="level-next">已达到当前最高等级</div>
                <div class="points-progress"><i :style="{ width: pointsProgress + '%' }"></i></div>
              </div>
            </div>
            <el-card shadow="never" class="profile-card points-record-card">
              <template #header><span class="card-title">积分明细</span></template>
              <el-empty v-if="!pointsSummary.records?.length" description="暂无积分记录" />
              <div v-else class="points-timeline">
                <div v-for="item in pointsSummary.records" :key="item.id" class="points-row">
                  <span class="points-dot" :class="{ minus: item.changePoints < 0 }"></span>
                  <div class="points-row-main"><strong>{{ item.reasonDesc || item.reasonType }}</strong><small>{{ item.reasonType }} · {{ formatTime(item.createTime) }}</small></div>
                  <b :class="{ minus: item.changePoints < 0 }">{{ item.changePoints > 0 ? '+' : '' }}{{ item.changePoints }}</b>
                  <em>余额 {{ item.balanceAfter }}</em>
                </div>
              </div>
            </el-card>
          </section>

          <!-- 意见反馈 -->
          <section v-if="activeMenu === 'feedback'" class="section-block">
            <div class="section-head"><h3>意见反馈</h3><el-button type="primary" @click="feedbackDialogVisible = true">提交新反馈</el-button></div>
            <div class="feedback-overview-grid">
              <div class="feedback-overview-card total"><span>累计反馈</span><strong>{{ feedbackOverview.total }}</strong><small>问题与建议均已留痕</small></div>
              <div class="feedback-overview-card pending"><span>处理中 / 待处理</span><strong>{{ feedbackOverview.pending }}</strong><small>等待管理员受理</small></div>
              <div class="feedback-overview-card replied"><span>已回复</span><strong>{{ feedbackOverview.replied }}</strong><small>可查看完整回复</small></div>
            </div>
            <el-card shadow="never" class="profile-card feedback-list-card">
              <template #header><span class="card-title">我的反馈记录</span></template>
              <el-empty v-if="!feedbackList.length" description="暂无反馈记录" />
              <div v-else class="feedback-list">
                <article v-for="item in feedbackList" :key="item.id" class="feedback-item clickable" @click="openFeedbackDetail(item)">
                  <div class="feedback-head"><div><el-tag size="small" effect="plain">{{ feedbackTypeText(item.feedbackType) }}</el-tag><strong>{{ item.title }}</strong></div><el-tag size="small" :type="feedbackStatusType(item.status)">{{ feedbackStatusText(item.status) }}</el-tag></div>
                  <p class="feedback-snippet">{{ item.content }}</p>
                  <div class="feedback-card-foot"><small>提交于 {{ formatTime(item.createTime) }}</small><span v-if="item.replyContent" class="has-reply">管理员已回复 · 点击查看详情 →</span><span v-else>点击查看详情与处理进度 →</span></div>
                </article>
              </div>
            </el-card>
          </section>

          <!-- 系统公告 -->
          <section v-if="activeMenu === 'announcements'" class="section-block">
            <div class="section-head"><h3>系统公告</h3><span class="section-count">共 {{ announcementList.length }} 条</span></div>
            <div class="announcement-list">
              <el-empty v-if="!announcementList.length" description="暂无系统公告" />
              <article v-for="item in announcementList" :key="item.id" class="announcement-card clickable" @click="openAnnouncement(item)">
                <div class="announcement-date"><strong>{{ String(item.publishTime || '').slice(8, 10) }}</strong><span>{{ String(item.publishTime || '').slice(5, 7) }}月</span></div>
                <div class="announcement-main"><div><span class="announcement-tag">{{ announcementTypeText(item.announcementType) }}</span><h4>{{ item.title }}</h4></div><p>{{ announcementSummary(item) }}</p><small>发布人：{{ item.publisherName || '系统管理员' }} · {{ formatTime(item.publishTime) }} · 点击查看全文 →</small></div>
              </article>
            </div>
          </section>

          <!-- 账号安全 -->
          <section v-if="activeMenu === 'security'" class="section-block">
            <div class="section-head">
              <h3>账号安全</h3>
              <el-tag :type="Number(profile?.accountStatus) === 1 ? 'success' : 'danger'" effect="plain">
                账号状态：{{ accountStatusText }}
              </el-tag>
            </div>
            <div class="security-overview" :class="`level-${securityLevelClass}`">
              <div class="security-score-block">
                <div class="security-ring" :style="{ '--score': `${profile?.securityScore || 0}%` }">
                  <div><strong>{{ profile?.securityScore ?? 0 }}</strong><span>安全分</span></div>
                </div>
                <div class="security-level-copy">
                  <span class="security-eyebrow">ACCOUNT SECURITY</span>
                  <h4>账号安全等级：{{ profile?.securityLevel || '低' }}</h4>
                  <div class="security-progress"><i :style="{ width: `${profile?.securityScore || 0}%` }"></i></div>
                  <p>{{ (profile?.securityBasis || ['正在评估账号安全状态'])[0] }}</p>
                </div>
              </div>
              <div class="security-facts">
                <div><span>上次修改密码</span><strong>{{ formatDate(profile?.passwordUpdateTime) }}</strong><small>密码强度：{{ passwordStrengthText(profile?.passwordStrength) }}</small></div>
                <div><span>上次登录</span><strong>{{ formatTime(profile?.lastLoginTime) }}</strong><small>IP：{{ profile?.lastLoginIp || '未记录' }}</small></div>
                <div><span>账号状态</span><strong :class="{ normal: Number(profile?.accountStatus) === 1 }">{{ accountStatusText }}</strong><small>状态正常，可正常使用系统</small></div>
              </div>
              <div class="security-basis">
                <span>等级计算依据</span>
                <ul><li v-for="(basis, index) in profile?.securityBasis || []" :key="index">{{ basis }}</li></ul>
              </div>
            </div>

            <div class="security-settings-list">
              <div class="security-setting-row">
                <span class="setting-icon password"><svg viewBox="0 0 24 24"><path d="M7 10V8a5 5 0 0 1 10 0v2h1.5a1.5 1.5 0 0 1 1.5 1.5v8A1.5 1.5 0 0 1 18.5 21h-13A1.5 1.5 0 0 1 4 19.5v-8A1.5 1.5 0 0 1 5.5 10H7zm2 0h6V8a3 3 0 0 0-6 0v2zm3 4.2a1.7 1.7 0 0 0-1 3.1V19h2v-1.7a1.7 1.7 0 0 0-1-3.1z" fill="currentColor"/></svg></span>
                <div class="setting-copy"><strong>登录密码</strong><span>已设置 · 上次修改于 {{ formatDate(profile?.passwordUpdateTime) }}</span><small>当前强度：{{ passwordStrengthText(profile?.passwordStrength) }}，建议使用字母与数字组合并定期更新</small></div>
                <el-button type="primary" plain @click="openPasswordDialog">修改</el-button>
              </div>

              <div class="security-setting-row">
                <span class="setting-icon login"><svg viewBox="0 0 24 24"><path d="M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zm1 4v5l3.6 2.1-.8 1.4L11 12.8V7h2zm-8 7H2.8a9.3 9.3 0 0 0 5 6.5L9 19.5A7 7 0 0 1 5 14zm14 0a7 7 0 0 1-4 5.5l1.2 1.6a9.3 9.3 0 0 0 5-6.5H19v-.6z" fill="currentColor"/></svg></span>
                <div class="setting-copy"><strong>登录记录</strong><span>最近一次登录：{{ formatTime(profile?.lastLoginTime) }} · IP {{ profile?.lastLoginIp || '未记录' }}</span><small>查看最近 10 次登录时间、IP、设备与结果</small></div>
                <el-button plain @click="toggleLoginRecords">{{ loginRecordsExpanded ? '收起' : '查看' }}</el-button>
              </div>

              <div v-if="loginRecordsExpanded" class="login-records-panel" v-loading="sectionLoading">
                <el-empty v-if="!loginRecords.length" description="暂无登录记录" :image-size="55" />
                <div v-for="record in loginRecords.slice(0, 10)" :key="record.id" class="login-record-row">
                  <span class="login-result-dot" :class="{ failed: !String(record.result || '成功').startsWith('成功') }"></span>
                  <div class="login-record-main"><strong>{{ formatTime(record.loginTime) }}</strong><span>IP：{{ record.ip || '-' }} · {{ browserName(record.userAgent) }}</span></div>
                  <el-tag size="small" :type="String(record.result || '成功').startsWith('成功') ? 'success' : 'danger'" effect="plain">{{ record.result || '成功' }}</el-tag>
                </div>
              </div>

              <div class="security-setting-row">
                <span class="setting-icon account"><svg viewBox="0 0 24 24"><path d="M12 12a4.5 4.5 0 1 0 0-9 4.5 4.5 0 0 0 0 9zm0 2c-4.4 0-8 2.2-8 5v1.5h16V19c0-2.8-3.6-5-8-5z" fill="currentColor"/></svg></span>
                <div class="setting-copy"><strong>账号信息</strong><span>用户名：{{ profile?.username || '-' }} · 角色：{{ roleName }} · {{ accountStatusText }}</span><small>注册于 {{ formatTime(profile?.createTime) }}，账号基础信息为只读</small></div>
                <el-button plain @click="accountInfoExpanded = !accountInfoExpanded">{{ accountInfoExpanded ? '收起' : '查看' }}</el-button>
              </div>
              <div v-if="accountInfoExpanded" class="account-info-panel">
                <div><span>用户名</span><strong>{{ profile?.username || '-' }}</strong></div>
                <div><span>角色</span><strong>{{ roleName }}（{{ roleCode }}）</strong></div>
                <div><span>注册时间</span><strong>{{ formatTime(profile?.createTime) }}</strong></div>
                <div><span>账号状态</span><strong>{{ accountStatusText }}</strong></div>
              </div>
            </div>
          </section>
        </main>
      </div>
    </div>

    <el-dialog v-model="importReportVisible" :title="`导入报告 · ${importReportFileName || '明细'}`" width="880px" destroy-on-close>
      <div class="report-summary">
        <span>总行数 {{ importReport.totalRows ?? 0 }}</span>
        <span>校验通过 {{ importReport.validCount ?? 0 }}</span>
        <span>成功 {{ importReport.importedCount ?? 0 }}</span>
        <span>重复 {{ importReport.duplicateCount ?? 0 }}</span>
        <span>失败 {{ importReport.invalidCount ?? 0 }}</span>
      </div>
      <el-table :data="importReport.rows || []" border stripe max-height="480" @row-click="toggleImportReportRow">
        <el-table-column prop="rowNumber" label="行号" width="70" />
        <el-table-column label="标题" min-width="210">
          <template #default="{ row }"><ExpandableText :text="row.title" :lines="2" /></template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }"><el-tag size="small" :type="importStatusTag(row.status)" effect="plain">{{ importStatusText(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="说明" min-width="260">
          <template #default="{ row }">
            <div class="report-expandable-cell" :class="{ expanded: isImportRowExpanded(row) }" @click.stop="toggleImportReportRow(row)">
              <span :class="{ clamped: !isImportRowExpanded(row) }">{{ row.message || '—' }}</span>
              <button v-if="String(row.message || '').length > 34" type="button">{{ isImportRowExpanded(row) ? '收起 ▴' : '展开全文 ▾' }}</button>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="原文链接" min-width="250"><template #default="{ row }"><a :href="row.sourceUrl" target="_blank" rel="noopener noreferrer" class="import-source-link">{{ row.sourceUrl }}</a></template></el-table-column>
      </el-table>
    </el-dialog>

    <el-dialog v-model="workPreviewVisible" :title="workPreviewTitle" width="820px" destroy-on-close class="work-preview-dialog">
      <div v-if="workPreviewRow" v-loading="workPreviewLoading" class="work-preview">
        <div class="work-preview-head">
          <div>
            <el-tag effect="plain">{{ workPreviewRow.categoryName || '未分类' }}</el-tag>
            <el-tag :type="workStatusType(workPreviewRow.status)" effect="plain">{{ workStatusText(workPreviewRow.status) }}</el-tag>
          </div>
          <span>更新于 {{ formatTime(workPreviewRow.updateTime) }}</span>
        </div>
        <h2>{{ workPreviewRow.title }}</h2>
        <div class="work-preview-meta">
          <span><b>信源</b>{{ workPreviewRow.sourceName || '—' }}</span>
          <span><b>事件</b>{{ workPreviewRow.eventName || '未关联事件' }}</span>
          <span><b>地区</b>{{ workPreviewRow.region || '—' }}</span>
          <span><b>更新时间</b>{{ formatTime(workPreviewRow.updateTime) }}</span>
        </div>
        <section v-if="workPreviewRow.status === 'rejected'" class="work-reject-box">
          <div><strong>本次驳回原因</strong><el-tag type="danger" effect="plain" size="small">需要修改后重提</el-tag></div>
          <p v-if="workPreviewLoading" class="work-reject-loading">正在加载审核记录，请稍候…</p>
          <p v-else>{{ latestWorkReject?.comment || '审核记录中暂无驳回意见，请联系审核编辑确认。' }}</p>
          <small v-if="latestWorkReject">审核人：{{ latestWorkReject.reviewerName || '审核编辑' }} · {{ formatTime(latestWorkReject.createTime) }}</small>
        </section>

        <section v-if="workPreviewRecords.length" class="work-preview-block work-progress-block">
          <h4>{{ workPreviewRow.status === 'pending' ? '当前审核进度' : '审核记录' }}</h4>
          <ReviewTimeline :records="workPreviewRecords" compact />
        </section>
        <img v-if="workPreviewRow.coverImage" :src="versionedImage(workPreviewRow.coverImage || FALLBACK_IMAGE)" class="work-preview-cover" :alt="workPreviewRow.title" @error="imageFallback" />
        <div v-if="workPreviewRow.imageCaption" class="work-preview-caption">{{ workPreviewRow.imageCaption }} · {{ workPreviewRow.imageCredit || '图片来源' }}</div>
        <section class="work-preview-block"><h4>摘要</h4><p>{{ workPreviewRow.summary || '暂无摘要' }}</p></section>
        <section class="work-preview-block"><h4>正文</h4><p v-for="(paragraph, index) in workPreviewParagraphs" :key="index">{{ paragraph }}</p><p v-if="!workPreviewParagraphs.length">暂无正文内容</p></section>
        <section class="work-preview-block work-source-block"><h4>信源与原文链接</h4><p>{{ workPreviewRow.sourceName || '未填写信源' }}</p><a v-if="workPreviewRow.sourceUrl" :href="workPreviewRow.sourceUrl" target="_blank" rel="noopener noreferrer">{{ workPreviewRow.sourceUrl }}</a><span v-else>未填写原文链接</span></section>

      </div>
      <template #footer>
        <el-button @click="workPreviewVisible = false">关闭</el-button>
        <el-button v-if="['draft', 'rejected'].includes(workPreviewRow?.status)" type="primary" @click="editWorkFromPreview">
          {{ workPreviewRow?.status === 'rejected' ? '编辑并重提' : '继续编辑' }}
        </el-button>
        <el-button v-if="workPreviewRow?.status === 'draft'" type="success" plain :loading="workSubmitting" @click="submitWorkFromPreview">提交审核</el-button>
        <el-button v-if="workPreviewRow?.status === 'published'" type="primary" @click="viewPublishedWork">查看前台页面</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="feedbackDialogVisible" title="提交新反馈" width="580px" destroy-on-close>
      <div class="feedback-dialog-tip"><strong>反馈会被管理员及时查看</strong><span>请写清使用角色、操作路径和期望效果；回复后会通过消息通知提醒你。</span></div>
      <el-form :model="feedbackForm" label-width="92px">
        <el-form-item label="反馈类型" required><el-select v-model="feedbackForm.feedbackType" style="width:220px"><el-option label="功能建议" value="SUGGESTION" /><el-option label="故障反馈" value="BUG" /><el-option label="内容问题" value="CONTENT" /><el-option label="其他" value="OTHER" /></el-select></el-form-item>
        <el-form-item label="标题" required><el-input v-model="feedbackForm.title" maxlength="120" show-word-limit placeholder="用一句话说明问题或建议" /></el-form-item>
        <el-form-item label="详细说明" required><el-input v-model="feedbackForm.content" type="textarea" :rows="5" maxlength="2000" show-word-limit placeholder="请描述具体场景、出现的问题和期望效果" /></el-form-item>
        <el-form-item label="联系方式"><el-input v-model="feedbackForm.contact" maxlength="100" placeholder="邮箱或电话（选填）" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="feedbackDialogVisible = false">取消</el-button><el-button type="primary" :loading="feedbackSubmitting" @click="submitFeedbackForm">提交反馈</el-button></template>
    </el-dialog>

    <el-dialog v-model="feedbackDetailVisible" title="反馈详情" width="640px" destroy-on-close>
      <div v-if="activeFeedback" class="feedback-detail">
        <div class="feedback-detail-head"><div><el-tag effect="plain">{{ feedbackTypeText(activeFeedback.feedbackType) }}</el-tag><el-tag :type="feedbackStatusType(activeFeedback.status)">{{ feedbackStatusText(activeFeedback.status) }}</el-tag></div><span>{{ formatTime(activeFeedback.createTime) }}</span></div>
        <h3>{{ activeFeedback.title }}</h3>
        <div class="feedback-detail-content"><label>反馈全文</label><p>{{ activeFeedback.content }}</p></div>
        <div class="feedback-detail-meta"><div><span>提交时间</span><strong>{{ formatTime(activeFeedback.createTime) }}</strong></div><div><span>当前状态</span><strong>{{ feedbackStatusText(activeFeedback.status) }}</strong></div><div><span>联系方式</span><strong>{{ activeFeedback.contact || '未填写' }}</strong></div></div>
        <div class="feedback-progress">
          <div class="progress-step done"><i>1</i><span>已提交</span></div>
          <div class="progress-step" :class="{ done: ['processing','replied','closed'].includes(activeFeedback.status) }"><i>2</i><span>管理员处理</span></div>
          <div class="progress-step" :class="{ done: activeFeedback.status === 'replied' || activeFeedback.status === 'closed' }"><i>3</i><span>{{ activeFeedback.status === 'closed' ? '已关闭' : '已回复' }}</span></div>
        </div>
        <div v-if="activeFeedback.replyContent" class="feedback-detail-reply"><label>管理员回复全文</label><p>{{ activeFeedback.replyContent }}</p><small>回复时间：{{ formatTime(activeFeedback.replyTime) }}</small></div>
        <div v-else class="feedback-no-reply">管理员尚未回复，当前处理进度：{{ feedbackStatusText(activeFeedback.status) }}。</div>
      </div>
      <template #footer><el-button type="primary" @click="feedbackDetailVisible = false">关闭</el-button></template>
    </el-dialog>

    <el-dialog v-model="passwordDialogVisible" title="修改登录密码" width="520px" destroy-on-close @closed="resetPasswordDialog">
      <div class="password-dialog-tip"><strong>修改成功后保持当前登录</strong><span>其他已登录设备不会自动退出；系统会向本人发送一条站内安全通知。</span></div>
      <el-form :model="passwordForm" label-width="96px" class="password-form">
        <el-form-item label="旧密码" required>
          <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入当前登录密码" autocomplete="current-password" />
        </el-form-item>
        <el-form-item label="新密码" required>
          <el-input v-model="passwordForm.newPassword" type="password" show-password maxlength="32" placeholder="6-32 位，建议字母+数字组合" autocomplete="new-password" />
          <div class="password-strength" :class="`strength-${newPasswordStrength.level}`">
            <div class="strength-head"><span>新密码强度</span><strong>{{ newPasswordStrength.label }}</strong></div>
            <div class="strength-track"><i :style="{ width: `${newPasswordStrength.percent}%` }"></i></div>
          </div>
          <ul class="password-rules">
            <li :class="{ pass: passwordRules.length }">6-32 位字符</li>
            <li :class="{ pass: passwordRules.letterAndDigit }">同时包含字母和数字</li>
            <li :class="{ pass: passwordRules.mixedCaseOrSymbol }">建议包含大小写或符号</li>
          </ul>
        </el-form-item>
        <el-form-item label="确认新密码" required>
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password maxlength="32" placeholder="请再次输入新密码" autocomplete="new-password" />
          <div v-if="passwordForm.confirmPassword && passwordForm.newPassword !== passwordForm.confirmPassword" class="password-mismatch">两次输入的新密码不一致</div>
          <div v-else-if="passwordForm.confirmPassword && passwordForm.newPassword && passwordForm.newPassword === passwordForm.confirmPassword" class="password-match">两次输入一致</div>
        </el-form-item>
        <el-alert v-if="passwordError" :title="passwordError" type="error" show-icon :closable="false" class="password-error" />
      </el-form>
      <template #footer><el-button @click="passwordDialogVisible = false">取消</el-button><el-button type="primary" :loading="passwordSaving" :disabled="!canSubmitPassword" @click="savePassword">确认修改</el-button></template>
    </el-dialog>

    <el-dialog v-model="notificationDetailVisible" title="通知详情" width="590px" destroy-on-close>
      <div v-if="activeNotification" class="notification-detail">
        <div class="notification-detail-top">
          <el-tag effect="plain">{{ notificationTypeText(activeNotification.type) }}</el-tag>
          <span v-if="activeNotification.type === 'REVIEW_APPROVED'" class="review-result-badge approved">✓ 已通过</span>
          <span v-else-if="activeNotification.type === 'REVIEW_REJECTED'" class="review-result-badge rejected">× 已驳回</span>
          <span v-else-if="activeNotification.type === 'NEWS_OFFLINE'" class="review-result-badge offline">− 已下线</span>
        </div>
        <h3>{{ activeNotification.targetTitle || activeNotification.title }}</h3>
        <p class="notification-detail-content">{{ activeNotification.content || '暂无详细内容' }}</p>
        <div class="notification-detail-grid">
          <div><span>通知标题</span><strong>{{ activeNotification.title }}</strong></div>
          <div><span>通知时间</span><strong>{{ formatTime(activeNotification.createTime) }}</strong></div>
          <div v-if="activeNotification.reviewerName"><span>审核人</span><strong>{{ activeNotification.reviewerName }}</strong></div>
          <div v-if="activeNotification.reviewTime"><span>审核时间</span><strong>{{ formatTime(activeNotification.reviewTime) }}</strong></div>
          <div v-if="activeNotification.publishedTime"><span>发布时间</span><strong>{{ formatTime(activeNotification.publishedTime) }}</strong></div>
        </div>
        <div v-if="activeNotification.reviewComment" class="notification-review-comment" :class="activeNotification.type === 'REVIEW_REJECTED' ? 'rejected' : 'approved'"><span>{{ activeNotification.type === 'REVIEW_REJECTED' ? '驳回原因（需修改）' : '审核意见' }}</span><p>{{ activeNotification.reviewComment }}</p></div>
      </div>
      <template #footer><el-button @click="notificationDetailVisible=false">关闭</el-button><el-button v-if="notificationDetailRoute" type="primary" @click="goNotificationTarget">{{ notificationActionText }}</el-button></template>
    </el-dialog>

    <el-dialog v-model="announcementDetailVisible" :title="activeAnnouncement?.title || '系统公告'" width="620px" destroy-on-close>
      <div v-if="activeAnnouncement" class="announcement-detail">
        <div class="announcement-detail-meta"><el-tag effect="plain">{{ announcementTypeText(activeAnnouncement.announcementType) }}</el-tag><span>发布人：{{ activeAnnouncement.publisherName || '系统管理员' }}</span><span>{{ activeAnnouncement.publisherDepartment || '系统管理部' }}</span><span>{{ formatTime(activeAnnouncement.publishTime) }}</span></div>
        <h3>{{ activeAnnouncement.title }}</h3>
        <div class="announcement-full-content"><p v-for="(paragraph, index) in announcementParagraphs(activeAnnouncement)" :key="index">{{ paragraph }}</p></div>
        <div class="announcement-sign">落款：{{ activeAnnouncement.publisherDepartment || '系统管理部' }}<br/>{{ String(activeAnnouncement.publishTime || '').slice(0, 10) }}</div>
      </div>
      <template #footer><el-button type="primary" @click="announcementDetailVisible=false">关闭</el-button></template>
    </el-dialog>
  </FrontLayout>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import FrontLayout from '@/components/FrontLayout.vue'
import MiniTrendChart from '@/components/MiniTrendChart.vue'
import MiniBarChart from '@/components/MiniBarChart.vue'
import ReviewTimeline from '@/components/ReviewTimeline.vue'
import ExpandableText from '@/components/ExpandableText.vue'
import { useUserStore } from '@/stores/user'
import {
  getProfile,
  updateProfile,
  changePassword,
  getLoginRecords,
  getViewHistory,
  clearViewHistory,
  getAdminOverview,
  getAnalystStats,
} from '@/api/profile'
import {
  getFollows,
  addFollow,
  updateFollow,
  markFollowRead,
  removeFollow as removeFollowApi,
} from '@/api/follow'
import {
  getNotifications,
  markNotificationRead as markNotificationReadApi,
  markAllNotificationsRead,
} from '@/api/notification'
import { getEditorWorks, getEditorImports, getEditorStats } from '@/api/editor'
import { getNewsDetail, submitNews } from '@/api/news'
import {
  getPendingList,
  getRecheckList,
  getMyReviewRecordsPage,
  getReviewStats,
  getReviewRecords,
} from '@/api/review'
import { getLogs } from '@/api/logs'
import { removeFavorite } from '@/api/favorite'
import { getMyPoints, getMyFeedback, submitFeedback, getAnnouncements } from '@/api/v14'
import { FALLBACK_IMAGE, imageFallback, versionedImage } from '@/utils/demoImages'
import { eventStatusText } from '@/utils/eventStatus'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const profile = ref(null)
const profileLoading = ref(false)
const sectionLoading = ref(false)
const errorMessage = ref('')
const sectionError = ref('')
const profileSections = ['info', 'points', 'feedback', 'announcements', 'history', 'follows', 'favorites', 'recommend', 'notifications', 'security', 'works', 'imports', 'editorStats', 'todo', 'reviewRecords', 'reviewStats', 'adminOverview', 'operations', 'analystStats']
const initialSection = profileSections.includes(String(route.query.section || '')) ? String(route.query.section) : 'info'
const activeMenu = ref(initialSection)
const profileSaving = ref(false)
const passwordSaving = ref(false)
const passwordDialogVisible = ref(false)
const passwordError = ref('')
const loginRecordsExpanded = ref(false)
const accountInfoExpanded = ref(false)
const profileForm = reactive({ realName: '', avatar: '', department: '', contact: '', bio: '' })
const passwordForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const history = ref([])
const follows = ref([])
const notifications = ref({ unreadCount: 0, list: [] })
const loginRecords = ref([])
const editorWorks = ref({ draft: [], pending: [], rejected: [], published: [] })
const editorImports = ref([])
const editorStats = ref({ trend: [], trend30: [], categoryDistribution: [] })
const workTab = ref(['draft', 'pending', 'rejected', 'published'].includes(String(route.query.workTab || '')) ? String(route.query.workTab) : 'draft')
const workPreviewVisible = ref(false)
const workPreviewRow = ref(null)
const workPreviewLoading = ref(false)
const workPreviewRecords = ref([])
const workSubmitting = ref(false)
const reviewPending = ref([])
const reviewRecheck = ref([])
const reviewRecords = ref([])
const reviewStats = ref({ trend: [], trend30: [], categoryDistribution: [] })
const reviewRecordFilter = reactive({ action: '', dateRange: [] })
const reviewRecordPage = reactive({ pageNum: 1, pageSize: 10, total: 0 })
const adminOverview = ref({ roleDistribution: [], newsStatusDistribution: [], newsTrend7: [], newsTrend30: [] })
const adminLogs = ref([])
const logFilter = reactive({ action: '', dateRange: [] })
const logPage = reactive({ pageNum: 1, pageSize: 10, total: 0 })
const analystStats = ref({
  topicNewsTrend: [],
  activityTrend7: [],
  activityTrend30: [],
  followCategoryStats: [],
  followTypeStats: [],
  followEvents: [],
})
const importReportVisible = ref(false)
const importReport = ref({})
const importReportFileName = ref('')
const expandedImportRows = ref(new Set())
const notificationDetailVisible = ref(false)
const activeNotification = ref(null)
const announcementDetailVisible = ref(false)
const activeAnnouncement = ref(null)
const pointsSummary = ref({ totalPoints: 0, level: '新锐读者', nextLevelPoints: 30, records: [] })
const feedbackList = ref([])
const feedbackSubmitting = ref(false)
const feedbackDialogVisible = ref(false)
const feedbackDetailVisible = ref(false)
const activeFeedback = ref(null)
const feedbackForm = reactive({ feedbackType: 'SUGGESTION', title: '', content: '', contact: '' })
const announcementList = ref([])

const roleMap = {
  ADMIN: '系统管理员',
  EDITOR: '新闻编辑',
  REVIEWER: '审核编辑',
  ANALYST: '研判分析员',
  USER: '普通用户',
}

const roleDescMap = {
  ADMIN: '查看系统管理数据、操作记录、通知与账号安全。',
  EDITOR: '管理我的稿件、导入记录、采编统计与个人通知。',
  REVIEWER: '处理审核待办、查看审核记录与统计，管理个人通知。',
  ANALYST: '管理关注对象、研判统计、通知与收藏事件。',
  USER: '管理个人资料、观看历史、关注、收藏与推荐内容。',
}

const roleCode = computed(() => profile.value?.roleCode || userStore.roleCode)
const roleName = computed(() => roleMap[roleCode.value] || roleCode.value || '-')
const roleDescription = computed(() => roleDescMap[roleCode.value] || '个人中心')
const avatarUrl = computed(() => profile.value?.avatar || '/images/avatar-default.svg')
const formAvatarUrl = computed(() => profileForm.avatar || '/images/avatar-default.svg')
const accountStatusText = computed(() => Number(profile.value?.accountStatus) === 1 ? '启用' : '禁用')
const unreadCount = computed(() => Number(notifications.value.unreadCount || 0))
const unreadBadgeText = computed(() => unreadCount.value > 99 ? '99+' : String(unreadCount.value))
const securityLevelClass = computed(() => ({ 高: 'high', 中: 'medium', 低: 'low' }[profile.value?.securityLevel] || 'low'))
const newPasswordStrength = computed(() => {
  const password = passwordForm.newPassword || ''
  let score = 0
  if (password.length >= 6) score++
  if (password.length >= 10) score++
  if (/[a-z]/.test(password) && /[A-Z]/.test(password)) score++
  if (/\d/.test(password)) score++
  if (/[^A-Za-z0-9]/.test(password)) score++
  if (!password) return { level: 'empty', label: '未输入', percent: 0 }
  if (password.length >= 10 && score >= 4) return { level: 'strong', label: '强', percent: 100 }
  if (password.length >= 8 && score >= 3) return { level: 'medium', label: '中', percent: 62 }
  return { level: 'weak', label: '弱', percent: 28 }
})
const passwordRules = computed(() => {
  const password = passwordForm.newPassword || ''
  return {
    length: password.length >= 6 && password.length <= 32,
    letterAndDigit: /[A-Za-z]/.test(password) && /\d/.test(password),
    mixedCaseOrSymbol: (/[a-z]/.test(password) && /[A-Z]/.test(password)) || /[^A-Za-z0-9]/.test(password),
  }
})
const canSubmitPassword = computed(() => Boolean(passwordForm.oldPassword && passwordRules.value.length
  && passwordForm.newPassword === passwordForm.confirmPassword && !passwordSaving.value))
const notificationDetailRoute = computed(() => activeNotification.value ? notificationRoute(activeNotification.value) : null)
const notificationActionText = computed(() => {
  const type = activeNotification.value?.type
  if (type === 'REVIEW_REJECTED' || type === 'NEWS_OFFLINE') return '去修改'
  if (type === 'REVIEW_APPROVED') return '查看已发布新闻'
  if (['NEWS_SUBMITTED', 'NEWS_RESUBMITTED'].includes(type)) return '前往审核'
  return '查看相关内容'
})
const pointsProgress = computed(() => {
  const total = Number(pointsSummary.value.totalPoints || 0)
  const next = Number(pointsSummary.value.nextLevelPoints || 0)
  if (!next) return 100
  const floor = total >= 100 ? 100 : total >= 60 ? 60 : total >= 30 ? 30 : 0
  return Math.min(100, Math.max(4, Math.round((total - floor) * 100 / Math.max(1, next - floor))))
})
const feedbackOverview = computed(() => ({
  total: feedbackList.value.length,
  pending: feedbackList.value.filter((item) => ['pending', 'processing'].includes(item.status)).length,
  replied: feedbackList.value.filter((item) => ['replied', 'closed'].includes(item.status)).length,
}))
const reviewApprovalRate = computed(() => {
  const approve = Number(reviewStats.value?.myApproveCount || 0)
  const reject = Number(reviewStats.value?.myRejectCount || 0)
  const total = approve + reject
  return total ? Math.round((approve * 1000) / total) / 10 : 0
})

const menus = computed(() => {
  const commonInfo = { key: 'info', label: '个人信息' }
  switch (roleCode.value) {
    case 'USER':
      return [
        commonInfo,
        { key: 'points', label: '积分与等级' },
        { key: 'feedback', label: '意见反馈' },
        { key: 'announcements', label: '系统公告' },
        { key: 'history', label: '观看历史' },
        { key: 'follows', label: '我的关注新闻' },
        { key: 'favorites', label: '我的收藏事件' },
        { key: 'recommend', label: '按关注分类推荐新闻' },
        { key: 'notifications', label: '消息通知' },
        { key: 'security', label: '账号安全' },
      ]
    case 'REVIEWER':
      return [
        commonInfo,
        { key: 'points', label: '积分与等级' },
        { key: 'feedback', label: '意见反馈' },
        { key: 'announcements', label: '系统公告' },
        { key: 'todo', label: '我的待办' },
        { key: 'reviewRecords', label: '我的审核记录' },
        { key: 'reviewStats', label: '审核统计' },
        { key: 'notifications', label: '消息通知' },
        { key: 'security', label: '账号安全' },
        { key: 'favorites', label: '我的收藏事件' },
      ]
    case 'ADMIN':
      return [
        commonInfo,
        { key: 'points', label: '积分与等级' },
        { key: 'feedback', label: '意见反馈' },
        { key: 'announcements', label: '系统公告' },
        { key: 'security', label: '账号安全' },
        { key: 'operations', label: '我的操作记录' },
        { key: 'notifications', label: '消息通知' },
        { key: 'adminOverview', label: '管理概览' },
      ]
    case 'EDITOR':
      return [
        commonInfo,
        { key: 'points', label: '积分与等级' },
        { key: 'feedback', label: '意见反馈' },
        { key: 'announcements', label: '系统公告' },
        { key: 'works', label: '我的稿件' },
        { key: 'imports', label: '我的导入记录' },
        { key: 'notifications', label: '消息通知' },
        { key: 'editorStats', label: '个人采编统计' },
        { key: 'security', label: '账号安全' },
        { key: 'favorites', label: '我的收藏事件' },
      ]
    case 'ANALYST':
      return [
        commonInfo,
        { key: 'points', label: '积分与等级' },
        { key: 'feedback', label: '意见反馈' },
        { key: 'announcements', label: '系统公告' },
        { key: 'follows', label: '我的关注' },
        { key: 'notifications', label: '消息通知' },
        { key: 'analystStats', label: '个人研判统计' },
        { key: 'security', label: '账号安全' },
        { key: 'favorites', label: '我的收藏事件' },
      ]
    default:
      return [commonInfo]
  }
})

const workTabs = [
  { status: 'draft', label: '草稿' },
  { status: 'pending', label: '待审' },
  { status: 'rejected', label: '被驳回' },
  { status: 'published', label: '已发布' },
]

const notificationTypeMap = {
  NEWS_SUBMITTED: '新稿提醒',
  NEWS_RESUBMITTED: '重新提交',
  REVIEW_APPROVED: '审核通过',
  REVIEW_REJECTED: '审核驳回',
  NEWS_OFFLINE: '稿件下线',
  COMMENT: '稿件评论',
  CITATION: '稿件引用',
  FOLLOW_UPDATE: '关注动态',
  SYSTEM: '系统通知',
  ABNORMAL: '异常提醒',
  ADMIN_REVIEW_REMINDER: '待审提醒',
  ADMIN_ALERT: '异常告警',
  PASSWORD_CHANGED: '密码修改',
  COMMENT_REPLY: '评论回复',
  FEEDBACK_REPLIED: '反馈回复',
  REPORT_HANDLED: '举报处理',
  CONTENT_WARNING: '内容提醒',
}

const reviewActionMap = {
  approve: '审核通过',
  reject: '审核驳回',
  offline: '下线',
}

const logActionMap = {
  LOGIN: '登录',
  NEWS_SUBMIT: '提交审核',
  REVIEW_APPROVE: '审核通过',
  REVIEW_REJECT: '审核驳回',
  NEWS_PUBLISH: '发布',
  NEWS_OFFLINE: '下线',
  CATEGORY_CREATE: '新增分类',
  CATEGORY_UPDATE: '编辑分类',
  CATEGORY_DELETE: '删除分类',
  SOURCE_UPDATE: '更新信源',
  TAG_CREATE: '新增标签',
  USER_UPDATE: '更新用户',
  USER_CREATE: '新增用户',
  USER_DISABLE: '禁用用户',
  USER_ENABLE: '启用用户',
  CATEGORY_CODE_UPDATE: '修改分类编码',
  SOURCE_CREATE: '新增信源',
  SOURCE_DELETE: '删除信源',
  TAG_UPDATE: '更新标签',
  TAG_DELETE: '删除标签',
  SYSTEM_SETTING: '系统设置',
}

const logActionOptions = [
  { value: 'LOGIN', label: '登录' },
  { value: 'CATEGORY_CREATE', label: '新增分类' },
  { value: 'CATEGORY_UPDATE', label: '编辑分类' },
  { value: 'SOURCE_UPDATE', label: '更新信源' },
  { value: 'TAG_CREATE', label: '新增标签' },
  { value: 'USER_UPDATE', label: '更新用户' },
  { value: 'SYSTEM_SETTING', label: '系统设置' },
]

const reviewActionOptions = [
  { value: 'approve', label: '审核通过' },
  { value: 'reject', label: '审核驳回' },
  { value: 'offline', label: '下线' },
]

const focusMap = {
  normal: { text: '普通关注', type: 'info' },
  watch: { text: '重点关注', type: 'warning' },
  high: { text: '高度关注', type: 'danger' },
}

function focusText(level) {
  return focusMap[level]?.text || level
}

function focusTagType(level) {
  return focusMap[level]?.type || 'info'
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 19)
}

function formatWaiting(value) {
  if (value === null || value === undefined) return '-'
  const hours = Number(value)
  if (!Number.isFinite(hours)) return '-'
  if (hours >= 24) {
    const days = Math.floor(hours / 24)
    const rest = Math.round(hours - days * 24)
    return `${days} 天${rest > 0 ? ` ${rest} 小时` : ''}`
  }
  return `${Math.round(hours * 10) / 10} 小时`
}

function priorityTagType(priority) {
  if (priority === '高') return 'danger'
  if (priority === '中') return 'warning'
  return 'info'
}

function workStatusText(status) {
  return { draft: '草稿', pending: '待审', rejected: '被驳回', published: '已发布', offline: '已下线' }[status] || status
}

function workStatusType(status) {
  return { draft: 'info', pending: 'warning', rejected: 'danger', published: 'success', offline: 'info' }[status] || 'info'
}

const workPreviewTitle = computed(() => workPreviewRow.value ? `稿件预览 · ${workStatusText(workPreviewRow.value.status)}` : '稿件预览')
const workPreviewParagraphs = computed(() => String(workPreviewRow.value?.content || '')
  .split(/\r?\n\s*\r?\n/)
  .map((item) => item.trim())
  .filter(Boolean))
const latestWorkReject = computed(() => [...workPreviewRecords.value]
  .filter((item) => item.action === 'reject')
  .sort((a, b) => String(b.createTime || '').localeCompare(String(a.createTime || '')))[0] || null)

function followTypeText(type) {
  const map = { NEWS: '新闻', EVENT: '事件', CATEGORY: '分类', TAG: '主题' }
  return map[type] || type
}

function notificationTypeText(type) {
  return notificationTypeMap[type] || type
}

function reviewActionText(action) {
  return reviewActionMap[action] || action
}

function reviewActionType(action) {
  return action === 'approve' ? 'success' : action === 'reject' ? 'danger' : 'warning'
}

function logActionText(action) {
  return logActionMap[action] || action
}

function goNews(id) {
  router.push(`/news/${id}`)
}

function goRoute(route) {
  if (route) router.push(route)
}

function goReview(newsId) {
  router.push({ path: '/admin/review', query: { newsId } })
}

function errorText(e) {
  return e?.response?.data?.message || e?.message || '请求失败'
}

async function loadProfile() {
  profileLoading.value = true
  errorMessage.value = ''
  try {
    const res = await getProfile()
    profile.value = res.result || null
    profileForm.realName = profile.value?.realName || ''
    profileForm.avatar = profile.value?.avatar || '/images/avatar-default.svg'
    profileForm.department = profile.value?.department || ''
    profileForm.contact = profile.value?.contact || ''
    profileForm.bio = profile.value?.bio || ''
    await loadNotifications(true)
  } catch (e) {
    errorMessage.value = errorText(e)
  } finally {
    profileLoading.value = false
  }
}

async function saveProfile() {
  const name = profileForm.realName.trim()
  if (!name) {
    ElMessage.warning('请输入昵称')
    return
  }
  profileSaving.value = true
  try {
    await updateProfile({
      realName: name,
      avatar: profileForm.avatar.trim() || '/images/avatar-default.svg',
      department: profileForm.department.trim(),
      contact: profileForm.contact.trim(),
      bio: profileForm.bio.trim(),
    })
    await userStore.fetchMe()
    profile.value.realName = name
    profile.value.avatar = profileForm.avatar.trim() || '/images/avatar-default.svg'
    profile.value.department = profileForm.department.trim()
    profile.value.contact = profileForm.contact.trim()
    profile.value.bio = profileForm.bio.trim()
    profileForm.realName = name
    ElMessage.success('个人信息已保存')
  } finally {
    profileSaving.value = false
  }
}

function resetAvatar() {
  profileForm.avatar = '/images/avatar-default.svg'
}

function formatDate(value) {
  if (!value) return '尚未记录'
  return String(value).replace('T', ' ').slice(0, 10)
}

function passwordStrengthText(value) {
  return { weak: '弱', medium: '中', strong: '强' }[value] || '弱'
}

function browserName(userAgent) {
  const text = String(userAgent || '')
  if (text.includes('Edg/')) return 'Microsoft Edge'
  if (text.includes('Chrome/')) return 'Chrome 浏览器'
  if (text.includes('Firefox/')) return 'Firefox 浏览器'
  if (text.includes('Safari/')) return 'Safari 浏览器'
  return text || '未知设备'
}

function openPasswordDialog() {
  resetPasswordDialog()
  passwordDialogVisible.value = true
}

function resetPasswordDialog() {
  Object.assign(passwordForm, { oldPassword: '', newPassword: '', confirmPassword: '' })
  passwordError.value = ''
}

async function toggleLoginRecords() {
  loginRecordsExpanded.value = !loginRecordsExpanded.value
  if (loginRecordsExpanded.value) {
    sectionLoading.value = true
    try { await loadLogins() } finally { sectionLoading.value = false }
  }
}

async function savePassword() {
  passwordError.value = ''
  if (!canSubmitPassword.value) {
    passwordError.value = '请检查旧密码、新密码规则及两次输入是否一致'
    return
  }
  passwordSaving.value = true
  try {
    await changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword,
    })
    passwordDialogVisible.value = false
    resetPasswordDialog()
    await Promise.all([loadProfile(), loadLogins(), loadNotifications(true)])
    ElMessage.success('密码修改成功，当前登录保持有效，已发送站内安全通知')
  } catch (e) {
    passwordError.value = errorText(e)
  } finally {
    passwordSaving.value = false
  }
}

async function loadHistory() {
  const res = await getViewHistory()
  history.value = res.result || []
}

async function clearHistory() {
  await ElMessageBox.confirm('确认清空全部观看历史？', '清空观看历史', { type: 'warning' })
  await clearViewHistory()
  history.value = []
  ElMessage.success('观看历史已清空')
}

async function loadFollows() {
  const res = await getFollows()
  follows.value = res.result || []
}

async function toggleFollowSpecial(item) {
  await updateFollow(item.id, !item.special)
  ElMessage.success(item.special ? '已取消特别关注' : '已设为特别关注')
  await loadFollows()
}

async function openFollow(item) {
  if (item.newActivity && item.id) {
    try {
      await markFollowRead(item.id)
    } catch (e) {
      // 记录已读失败不阻断跳转
    }
  }
  goRoute(item.route)
}

async function removeFollow(item) {
  await ElMessageBox.confirm(`确认取消关注《${item.title}》？`, '取消关注', { type: 'warning' })
  await removeFollowApi(item.id)
  ElMessage.success('已取消关注')
  await loadFollows()
}

async function setFavoriteSpecial(item) {
  await addFollow('EVENT', item.id, true)
  ElMessage.success('已设为特别关注')
}

async function cancelFavorite(item) {
  try {
    await ElMessageBox.confirm(`确定取消收藏“${item.eventName}”吗？`, '取消收藏', {
      type: 'warning',
      confirmButtonText: '取消收藏',
      cancelButtonText: '再想想',
    })
  } catch (e) {
    return
  }
  await removeFavorite(item.id)
  ElMessage.success('已取消收藏')
  await loadProfile()
}

async function loadLogins() {
  const res = await getLoginRecords()
  loginRecords.value = res.result || []
}

async function loadNotifications(silent = false) {
  try {
    const res = await getNotifications()
    notifications.value = res.result || { unreadCount: 0, list: [] }
  } catch (e) {
    if (!silent) throw e
  }
}

async function markNotificationRead(item) {
  await markNotificationReadApi(item.id)
  item.isRead = 1
  notifications.value.unreadCount = Math.max(0, unreadCount.value - 1)
}

async function markAllRead() {
  await markAllNotificationsRead()
  notifications.value.list.forEach((item) => (item.isRead = 1))
  notifications.value.unreadCount = 0
  ElMessage.success('全部通知已标为已读')
}

function notificationRoute(item) {
  if (roleCode.value === 'REVIEWER' && ['NEWS_SUBMITTED', 'NEWS_RESUBMITTED'].includes(item.type)) {
    return { path: '/admin/review', query: { newsId: item.targetId } }
  }
  if (roleCode.value === 'EDITOR' && item.targetType === 'NEWS') {
    if (['REVIEW_REJECTED', 'NEWS_OFFLINE'].includes(item.type)) {
      return { path: '/admin/news', query: { edit: item.targetId } }
    }
    return `/news/${item.targetId}`
  }
  if (roleCode.value === 'ADMIN') {
    if (item.type === 'ADMIN_ALERT' || item.type === 'ABNORMAL') return '/admin/logs'
    if (['ADMIN_REVIEW_REMINDER', 'SYSTEM'].includes(item.type)) return '/admin/dashboard'
  }
  if (!item.targetType || !item.targetId) return null
  if (item.targetType === 'NEWS') return `/news/${item.targetId}`
  if (item.targetType === 'EVENT') return `/events/${item.targetId}`
  if (item.targetType === 'CATEGORY') return `/category/${item.targetId}`
  if (item.targetType === 'TAG') return { path: '/news', query: { tagId: item.targetId } }
  return null
}

async function openNotification(item) {
  if (item.isRead === 0) {
    try {
      await markNotificationRead(item)
    } catch (e) {}
  }
  activeNotification.value = item
  notificationDetailVisible.value = true
}

function goNotificationTarget() {
  if (notificationDetailRoute.value) {
    notificationDetailVisible.value = false
    router.push(notificationDetailRoute.value)
  }
}

async function loadEditorWorks() {
  const res = await getEditorWorks()
  const data = res.result || {}
  editorWorks.value = {
    draft: data.draft || [],
    pending: data.pending || [],
    rejected: data.rejected || [],
    published: data.published || [],
  }
}

async function loadEditorImports() {
  const res = await getEditorImports()
  editorImports.value = res.result || []
}

async function loadEditorStats() {
  const res = await getEditorStats()
  editorStats.value = res.result || { trend: [], trend30: [], categoryDistribution: [] }
}

function openImportReport(row) {
  let report = {}
  try {
    report = row.reportJson ? JSON.parse(row.reportJson) : {}
  } catch (e) {
    report = {}
  }
  importReport.value = report
  importReportFileName.value = row.fileName || ''
  expandedImportRows.value = new Set()
  importReportVisible.value = true
}

function importRowKey(row) {
  return `${row.rowNumber ?? ''}-${row.title ?? ''}-${row.sourceUrl ?? ''}`
}

function isImportRowExpanded(row) {
  return expandedImportRows.value.has(importRowKey(row))
}

function toggleImportReportRow(row) {
  const next = new Set(expandedImportRows.value)
  const key = importRowKey(row)
  if (next.has(key)) next.delete(key)
  else next.add(key)
  expandedImportRows.value = next
}

async function openWorkPreview(row) {
  if (!row?.id) return
  workPreviewRow.value = { ...row }
  workPreviewRecords.value = []
  workPreviewVisible.value = true
  workPreviewLoading.value = true
  try {
    const [detailRes, recordsRes] = await Promise.all([
      getNewsDetail(row.id).catch(() => ({ result: row })),
      getReviewRecords(row.id).catch(() => ({ result: [] })),
    ])
    workPreviewRow.value = { ...row, ...(detailRes.result || {}) }
    workPreviewRecords.value = recordsRes.result || []
  } finally {
    workPreviewLoading.value = false
  }
}

function editWorkFromPreview() {
  if (!workPreviewRow.value?.id) return
  const id = workPreviewRow.value.id
  workPreviewVisible.value = false
  router.push({ path: '/admin/news', query: { edit: id } })
}

async function submitWorkFromPreview() {
  if (!workPreviewRow.value?.id) return
  try {
    await ElMessageBox.confirm(`确认提交《${workPreviewRow.value.title}》进入审核？`, '提交审核', { type: 'warning' })
    workSubmitting.value = true
    await submitNews(workPreviewRow.value.id)
    ElMessage.success('稿件已提交审核')
    workPreviewVisible.value = false
    workTab.value = 'pending'
    await loadEditorWorks()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error.response?.data?.message || '提交失败')
  } finally {
    workSubmitting.value = false
  }
}

function viewPublishedWork() {
  if (!workPreviewRow.value?.id) return
  const id = workPreviewRow.value.id
  workPreviewVisible.value = false
  goNews(id)
}

function importStatusText(status) {
  return {
    imported: '导入成功', valid: '校验通过', duplicate: '重复跳过', invalid: '校验失败', failed: '导入失败',
    导入成功: '导入成功', 校验通过: '校验通过', 重复跳过: '重复跳过', 校验失败: '校验失败',
  }[status] || status || '未知'
}

function importStatusTag(status) {
  if (['imported', 'valid', '导入成功', '校验通过'].includes(status)) return 'success'
  if (['duplicate', '重复跳过'].includes(status)) return 'warning'
  if (['invalid', 'failed', '校验失败', '导入失败'].includes(status)) return 'danger'
  return 'info'
}

async function loadReviewerTodo() {
  const [pendingRes, recheckRes] = await Promise.all([getPendingList(), getRecheckList()])
  reviewPending.value = pendingRes.result || []
  reviewRecheck.value = recheckRes.result || []
}

async function loadReviewerRecords(page = 1) {
  reviewRecordPage.pageNum = page
  const params = { pageNum: reviewRecordPage.pageNum, pageSize: reviewRecordPage.pageSize }
  if (reviewRecordFilter.action) params.action = reviewRecordFilter.action
  if (reviewRecordFilter.dateRange?.length === 2) {
    params.startDate = reviewRecordFilter.dateRange[0]
    params.endDate = reviewRecordFilter.dateRange[1]
  }
  const res = await getMyReviewRecordsPage(params)
  reviewRecords.value = res.result?.records || []
  reviewRecordPage.total = res.result?.total || 0
}

function searchReviewRecords() {
  loadReviewerRecords(1)
}

function resetReviewRecords() {
  reviewRecordFilter.action = ''
  reviewRecordFilter.dateRange = []
  loadReviewerRecords(1)
}

function handleReviewRecordPageChange(page) {
  loadReviewerRecords(page)
}

async function loadReviewerStats() {
  const res = await getReviewStats()
  reviewStats.value = res.result || { trend: [], trend30: [], categoryDistribution: [] }
}

async function loadAdminOverview() {
  const res = await getAdminOverview()
  adminOverview.value = res.result || { roleDistribution: [], newsStatusDistribution: [], newsTrend7: [], newsTrend30: [] }
}

async function loadAdminLogs(page = 1) {
  logPage.pageNum = page
  const params = { pageNum: logPage.pageNum, pageSize: logPage.pageSize, mine: true }
  if (logFilter.action) params.action = logFilter.action
  if (logFilter.dateRange?.length === 2) {
    params.startDate = logFilter.dateRange[0]
    params.endDate = logFilter.dateRange[1]
  }
  const res = await getLogs(params)
  adminLogs.value = res.result?.records || []
  logPage.total = res.result?.total || 0
}

function searchAdminLogs() {
  loadAdminLogs(1)
}

function resetAdminLogs() {
  logFilter.action = ''
  logFilter.dateRange = []
  loadAdminLogs(1)
}

function handleAdminLogPageChange(page) {
  loadAdminLogs(page)
}

async function loadAnalystStats() {
  const res = await getAnalystStats()
  analystStats.value = res.result || {
    topicNewsTrend: [],
    activityTrend7: [],
    activityTrend30: [],
    followCategoryStats: [],
    followTypeStats: [],
    followEvents: [],
  }
}

async function loadPoints() {
  const res = await getMyPoints()
  pointsSummary.value = res.result || { totalPoints: 0, level: '新锐读者', nextLevelPoints: 30, records: [] }
}

async function loadFeedback() {
  const res = await getMyFeedback()
  feedbackList.value = res.result || []
}

async function loadAnnouncements() {
  const res = await getAnnouncements(20)
  announcementList.value = res.result || []
}

function announcementParagraphs(item) {
  return String(item?.content || '').split(/\r?\n+/).map((line) => line.trim()).filter(Boolean)
}

function announcementSummary(item) {
  const first = announcementParagraphs(item)[0] || item?.content || '暂无摘要'
  const clean = first.replace(/^[一二三四五六七八九十]+、[^：:]*[：:]?/, '').trim()
  return clean.length > 92 ? `${clean.slice(0, 92)}…` : clean
}

function openAnnouncement(item) {
  activeAnnouncement.value = item
  announcementDetailVisible.value = true
}

async function submitFeedbackForm() {
  if (!feedbackForm.title.trim() || !feedbackForm.content.trim()) {
    ElMessage.warning('请填写反馈标题和详细说明')
    return
  }
  feedbackSubmitting.value = true
  try {
    await submitFeedback({ ...feedbackForm, title: feedbackForm.title.trim(), content: feedbackForm.content.trim(), contact: feedbackForm.contact.trim() })
    ElMessage.success('反馈已提交，管理员回复后会收到通知')
    Object.assign(feedbackForm, { feedbackType: 'SUGGESTION', title: '', content: '', contact: '' })
    feedbackDialogVisible.value = false
    await loadFeedback()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '反馈提交失败')
  } finally {
    feedbackSubmitting.value = false
  }
}

function openFeedbackDetail(item) {
  activeFeedback.value = item
  feedbackDetailVisible.value = true
}

function feedbackTypeText(type) { return { SUGGESTION: '功能建议', BUG: '故障反馈', CONTENT: '内容问题', OTHER: '其他' }[type] || type }
function feedbackStatusText(status) { return { pending: '待处理', processing: '处理中', replied: '已回复', closed: '已关闭' }[status] || status }
function feedbackStatusType(status) { return { pending: 'warning', processing: 'primary', replied: 'success', closed: 'info' }[status] || 'info' }
function announcementTypeText(type) { return { NOTICE: '通知', MAINTENANCE: '维护', ACTIVITY: '活动', POLICY: '制度' }[type] || type }

async function loadSection(key) {
  if (!key || key === 'info' || key === 'recommend') return
  sectionLoading.value = true
  sectionError.value = ''
  try {
    switch (key) {
      case 'history':
        await loadHistory()
        break
      case 'follows':
        await loadFollows()
        break
      case 'favorites':
        await loadProfile()
        break
      case 'works':
        await loadEditorWorks()
        break
      case 'imports':
        await loadEditorImports()
        break
      case 'editorStats':
        await loadEditorStats()
        break
      case 'todo':
        await loadReviewerTodo()
        break
      case 'reviewRecords':
        await loadReviewerRecords(1)
        break
      case 'reviewStats':
        await loadReviewerStats()
        break
      case 'adminOverview':
        await loadAdminOverview()
        break
      case 'operations':
        await loadAdminLogs(1)
        break
      case 'analystStats':
        await loadAnalystStats()
        break
      case 'notifications':
        await loadNotifications()
        break
      case 'security':
        await Promise.all([loadProfile(), loadLogins()])
        break
      case 'points':
        await loadPoints()
        break
      case 'feedback':
        await loadFeedback()
        break
      case 'announcements':
        await loadAnnouncements()
        break
      default:
        break
    }
  } catch (e) {
    sectionError.value = errorText(e)
  } finally {
    sectionLoading.value = false
  }
}

function syncProfileQuery() {
  const query = { ...route.query, section: activeMenu.value }
  if (activeMenu.value === 'works') query.workTab = workTab.value
  else delete query.workTab
  const scrollY = window.scrollY
  router.replace({ path: '/profile', query }).then(() => nextTick(() => window.scrollTo({ top: scrollY })))
}

function handleMenuSelect(key) {
  activeMenu.value = key
  syncProfileQuery()
  loadSection(key)
}

watch(workTab, () => {
  if (activeMenu.value === 'works') syncProfileQuery()
})

onMounted(async () => {
  await loadProfile()
  if (activeMenu.value !== 'info') await loadSection(activeMenu.value)
})
</script>

<style scoped>
.profile-page {
  min-height: 420px;
}

.page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.header-tags {
  display: flex;
  align-items: center;
  gap: 8px;
}

.page-title {
  margin: 0 0 4px;
  color: #1f4e79;
  font-size: 22px;
}

.page-desc {
  margin: 0;
  color: #909399;
  font-size: 13px;
}

.error-alert {
  margin-bottom: 16px;
}

.profile-shell {
  display: flex;
  align-items: flex-start;
  gap: 18px;
  min-height: 360px;
}

.profile-sidebar {
  width: 230px;
  flex-shrink: 0;
  position: sticky;
  top: 88px;
  background: #ffffff;
  border: 1px solid #e4e7ed;
  border-radius: 10px;
  overflow: hidden;
}

.sidebar-user {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 18px 16px;
  background: linear-gradient(110deg, #1f4e79, #2e75b6);
  color: #ffffff;
}

.sidebar-avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: #ffffff;
  flex-shrink: 0;
}

.sidebar-user-info {
  min-width: 0;
}

.sidebar-name {
  font-size: 15px;
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sidebar-role {
  margin-top: 4px;
  font-size: 12px;
  opacity: 0.8;
}

.profile-menu {
  border-right: none;
  padding: 6px 0 10px;
}

.profile-menu :deep(.el-menu-item) {
  height: 44px;
  line-height: 44px;
  display: flex;
  align-items: center;
}

.profile-menu :deep(.el-menu-item.is-active) {
  background: #edf5fd;
  color: #1f4e79;
  font-weight: 700;
}

.menu-item-label { flex: 1; min-width: 0; }
.menu-unread-pill {
  flex-shrink: 0;
  min-width: 22px;
  height: 20px;
  padding: 0 7px;
  margin-left: 8px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  box-sizing: border-box;
  color: #fff;
  background: #dc2626;
  box-shadow: 0 2px 6px rgba(220,38,38,.28);
  font-size: 11px;
  font-weight: 700;
  line-height: 1;
  font-variant-numeric: tabular-nums;
}

.profile-main {
  flex: 1;
  min-width: 0;
}

.section-block {
  margin-bottom: 18px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 12px;
}

.section-head h3 {
  margin: 0;
  color: #1f4e79;
  font-size: 18px;
}

.section-count {
  margin-right: 10px;
  color: #909399;
  font-size: 13px;
}

.unread-count {
  color: #c00000;
  font-weight: 600;
}

.profile-card {
  border-radius: 10px;
  margin-bottom: 16px;
}

.card-title {
  color: #1f4e79;
  font-size: 15px;
  font-weight: 600;
}

.section-error {
  margin-bottom: 14px;
}

.info-top {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 18px;
}

.info-avatar {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  flex-shrink: 0;
}

.info-brief {
  flex: 1;
  min-width: 0;
}

.info-brief h4 {
  margin: 0 0 6px;
  color: #1f2d3d;
  font-size: 20px;
}

.info-brief p {
  margin: 0;
  color: #909399;
  font-size: 13px;
}

.info-descriptions {
  margin-bottom: 4px;
}

.history-list,
.follow-list,
.notification-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.history-item,
.follow-item {
  display: flex;
  gap: 14px;
  padding: 12px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.history-item:hover,
.follow-item:hover {
  border-color: #9fc4e8;
  box-shadow: 0 2px 10px rgba(31, 78, 121, 0.06);
}

.history-item img,
.follow-item img {
  width: 150px;
  height: 96px;
  object-fit: cover;
  border-radius: 6px;
  background: #eef3f9;
  flex-shrink: 0;
}

.history-body,
.follow-body {
  min-width: 0;
  flex: 1;
}

.history-head,
.follow-title-wrap {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.history-head h4,
.follow-head h4 {
  margin: 0;
  color: #1f2d3d;
  font-size: 15px;
  line-height: 1.5;
}

.history-body p,
.follow-body p {
  margin: 8px 0;
  color: #606266;
  font-size: 13px;
  line-height: 1.65;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.history-body span,
.follow-meta {
  color: #909399;
  font-size: 12px;
}

.follow-item.special {
  border-left: 4px solid #c00000;
  background: #fffafa;
}

.follow-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}

.follow-actions {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}

.follow-tip {
  margin-bottom: 12px;
}

.heart-btn {
  border: none;
  background: transparent;
  cursor: pointer;
  font-size: 22px;
  line-height: 1;
  padding: 0 2px;
  color: #b6bdc8;
}

.heart-btn.special {
  color: #c00000;
}

.favorite-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 14px;
}

.favorite-card {
  border-radius: 8px;
  overflow: hidden;
}

.favorite-card :deep(.el-card__body) {
  padding: 0;
}

.favorite-cover {
  display: block;
  width: 100%;
  height: 140px;
  object-fit: cover;
  background: #eef3f9;
}

.favorite-body {
  padding: 14px;
}

.favorite-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.favorite-head h4 {
  margin: 0;
  color: #1f2d3d;
  font-size: 15px;
  line-height: 1.5;
  cursor: pointer;
}

.favorite-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin: 8px 0;
  color: #909399;
  font-size: 12px;
}

.favorite-progress {
  margin: 0 0 10px;
  color: #606266;
  font-size: 13px;
  line-height: 1.6;
}

.latest-news {
  padding: 10px;
  border-radius: 6px;
  background: #f5f8fc;
}

.latest-label {
  margin-bottom: 6px;
  color: #1f4e79;
  font-size: 12px;
  font-weight: 700;
}

.latest-title {
  color: #303133;
  font-size: 13px;
  line-height: 1.5;
  cursor: pointer;
}

.latest-news span {
  color: #909399;
  font-size: 11px;
}

.favorite-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 12px;
}

.recommend-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(310px, 1fr));
  gap: 14px;
}

.recommend-card {
  border-radius: 8px;
  cursor: pointer;
}

.recommend-card :deep(.el-card__body) {
  display: flex;
  gap: 12px;
  padding: 12px;
}

.recommend-card img {
  width: 128px;
  height: 88px;
  object-fit: cover;
  border-radius: 6px;
  flex-shrink: 0;
  background: #eef3f9;
}

.recommend-body {
  min-width: 0;
  flex: 1;
}

.recommend-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #909399;
  font-size: 12px;
}

.recommend-body h4 {
  margin: 8px 0 6px;
  color: #1f2d3d;
  font-size: 14px;
  line-height: 1.5;
}

.recommend-body p {
  margin: 0 0 6px;
  color: #606266;
  font-size: 12px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.recommend-body span {
  color: #909399;
  font-size: 11px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}

.stat-box {
  padding: 14px 16px;
  border-radius: 8px;
  background: #ffffff;
  border: 1px solid #e4e7ed;
  border-left: 4px solid #1f4e79;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.stat-box span {
  color: #909399;
  font-size: 13px;
}

.stat-box strong {
  color: #1f4e79;
  font-size: 25px;
  line-height: 1.2;
}

.stat-box.warning {
  border-left-color: #bf8f00;
}

.todo-card {
  margin-bottom: 16px;
}

.todo-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.todo-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 12px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
}

.todo-main {
  min-width: 0;
  flex: 1;
}

.todo-main h4 {
  margin: 0 0 6px;
  color: #1f2d3d;
  font-size: 14px;
  line-height: 1.5;
}

.todo-main p {
  margin: 0 0 6px;
  color: #606266;
  font-size: 12px;
  line-height: 1.6;
}

.todo-main span {
  color: #909399;
  font-size: 12px;
}

.quick-links {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.notification-item {
  position: relative;
  display: flex;
  gap: 10px;
  padding: 14px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  background: #ffffff;
}

.notification-item.unread {
  background: #f5f9fe;
  border-color: #c7dff5;
}

.unread-dot {
  width: 8px;
  height: 8px;
  margin-top: 6px;
  border-radius: 50%;
  background: #c00000;
  flex-shrink: 0;
}

.notification-body {
  flex: 1;
  min-width: 0;
}

.notification-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}

.notification-head strong {
  margin-left: 8px;
  color: #1f2d3d;
  font-size: 14px;
}

.notification-time {
  color: #909399;
  font-size: 12px;
  white-space: nowrap;
}

.notification-body p {
  margin: 8px 0 4px;
  color: #606266;
  font-size: 13px;
  line-height: 1.7;
}

.notification-actions {
  display: flex;
  gap: 10px;
}

.failure-summary {
  white-space: normal;
  line-height: 1.5;
}

.report-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 24px;
  margin-bottom: 12px;
  color: #606266;
  font-size: 13px;
}

.profile-form {
  max-width: 820px;
}

.form-tip {
  margin-top: 6px;
  color: #909399;
  font-size: 12px;
  line-height: 1.5;
}

.form-tip code {
  color: #1f4e79;
  background: #edf5fd;
  padding: 1px 5px;
  border-radius: 3px;
}

.filter-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}

.pagination-bar {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}

.chart-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}

.chart-grid .profile-card {
  margin-bottom: 0;
}

.todo-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 16px;
  margin-top: 6px;
  color: #909399;
  font-size: 12px;
}

.follow-event-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.follow-event-item {
  display: flex;
  gap: 12px;
  padding: 10px;
  border: 1px solid #edf0f5;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;
}

.follow-event-item:hover {
  background: #f7faff;
}

.follow-event-item img {
  width: 140px;
  height: 82px;
  object-fit: cover;
  border-radius: 6px;
  flex-shrink: 0;
  background: #eef3f9;
}

.follow-event-body {
  min-width: 0;
  flex: 1;
}

.follow-event-title {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.follow-event-title h4 {
  margin: 0;
  color: #1f2d3d;
  font-size: 14px;
}

.follow-event-body p {
  margin: 6px 0;
  color: #606266;
  font-size: 13px;
  line-height: 1.6;
}

.follow-event-body > span {
  color: #909399;
  font-size: 12px;
}

.profile-shell { width: 100%; }
.points-hero {
  margin-bottom: 16px; padding: 22px 24px; border-radius: 13px;
  display: flex; align-items: center; justify-content: space-between; gap: 24px;
  color: #fff; background: linear-gradient(120deg,#0d2d55,#1d4ed8 58%,#6d28d9);
  box-shadow: 0 8px 24px rgba(29,78,216,.18);
}
.points-eyebrow { color: #93c5fd; font-size: 10px; font-weight: 800; letter-spacing: 2px; }
.points-total { margin: 4px 0 8px; font-size: 38px; font-weight: 900; line-height: 1.1; }
.points-total small { font-size: 13px; font-weight: 500; opacity: .72; }
.points-level-box { width: min(330px, 45%); padding: 13px 15px; border-radius: 10px; background: rgba(255,255,255,.11); }
.points-level-box > div:first-child { display: flex; justify-content: space-between; align-items: center; }
.points-level-box span { color: rgba(255,255,255,.66); font-size: 11px; }
.points-level-box strong { font-size: 15px; }
.level-next { margin: 8px 0 6px; color: rgba(255,255,255,.68); font-size: 10px; }
.points-progress { height: 7px; border-radius: 999px; background: rgba(255,255,255,.18); overflow: hidden; }
.points-progress i { display: block; height: 100%; border-radius: inherit; background: linear-gradient(90deg,#fde68a,#fff); }
.points-record-card { border-top: 3px solid #6d28d9; }
.points-timeline { display: flex; flex-direction: column; }
.points-row { position: relative; display: grid; grid-template-columns: 18px 1fr 55px 75px; align-items: center; gap: 9px; padding: 11px 4px; border-bottom: 1px solid #edf1f6; }
.points-dot { width: 9px; height: 9px; border-radius: 50%; background: #22c55e; box-shadow: 0 0 0 4px #dcfce7; }
.points-dot.minus { background: #ef4444; box-shadow: 0 0 0 4px #fee2e2; }
.points-row-main { min-width: 0; }
.points-row-main strong { display: block; color: #334155; font-size: 13px; }
.points-row-main small { color: #94a3b8; font-size: 10px; }
.points-row > b { color: #15803d; text-align: right; font-size: 14px; }
.points-row > b.minus { color: #dc2626; }
.points-row em { color: #94a3b8; font-style: normal; font-size: 10px; text-align: right; }
.feedback-form-card { border-top: 3px solid #0f766e; }
.feedback-list { display: flex; flex-direction: column; gap: 11px; }
.feedback-item { padding: 13px; border: 1px solid #dbe4ef; border-radius: 9px; background: #fbfdff; }
.feedback-head { display: flex; justify-content: space-between; align-items: center; gap: 10px; }
.feedback-head > div { display: flex; align-items: center; gap: 8px; min-width: 0; }
.feedback-head strong { color: #27384f; font-size: 14px; }
.feedback-item > p { margin: 9px 0; color: #516075; font-size: 12px; line-height: 1.7; }
.feedback-reply { padding: 10px 11px; border-radius: 7px; background: #ecfdf5; border-left: 3px solid #10b981; }
.feedback-reply b { display: block; margin-bottom: 3px; color: #047857; font-size: 11px; }
.feedback-reply span { color: #365b50; font-size: 12px; line-height: 1.65; }
.feedback-reply small { display: block; margin-top: 4px; color: #7ca99b; font-size: 9px; }
.feedback-time { display: block; margin-top: 6px; color: #94a3b8; font-size: 10px; }
.feedback-overview-grid { display: grid; grid-template-columns: repeat(3,minmax(0,1fr)); gap: 13px; margin-bottom: 15px; }
.feedback-overview-card { position: relative; min-height: 112px; padding: 17px 18px; border-radius: 12px; overflow: hidden; color: #fff; box-shadow: 0 8px 22px rgba(15,23,42,.09); }
.feedback-overview-card::after { content: ''; position: absolute; right: -26px; top: -34px; width: 108px; height: 108px; border: 18px solid rgba(255,255,255,.09); border-radius: 50%; }
.feedback-overview-card.total { background: linear-gradient(120deg,#0f3c75,#2563eb); }
.feedback-overview-card.pending { background: linear-gradient(120deg,#9a4b09,#f59e0b); }
.feedback-overview-card.replied { background: linear-gradient(120deg,#086b51,#10b981); }
.feedback-overview-card span, .feedback-overview-card small { display: block; position: relative; z-index: 1; color: rgba(255,255,255,.78); }
.feedback-overview-card span { font-size: 12px; font-weight: 600; }
.feedback-overview-card strong { display: block; position: relative; z-index: 1; margin: 5px 0 2px; font-size: 30px; line-height: 1.1; }
.feedback-overview-card small { font-size: 10px; }
.feedback-list-card { border-top: 3px solid #0f766e; }
.feedback-item.clickable { cursor: pointer; transition: transform .18s ease, box-shadow .18s ease, border-color .18s ease; }
.feedback-item.clickable:hover { transform: translateY(-1px); border-color: #7dd3c7; box-shadow: 0 8px 20px rgba(15,118,110,.1); }
.feedback-snippet { display: -webkit-box; -webkit-box-orient: vertical; -webkit-line-clamp: 2; overflow: hidden; }
.feedback-card-foot { display: flex; align-items: center; justify-content: space-between; gap: 10px; color: #94a3b8; font-size: 10px; }
.feedback-card-foot .has-reply { color: #047857; font-weight: 700; }
.feedback-dialog-tip { margin-bottom: 15px; padding: 11px 13px; border-radius: 9px; background: #eff6ff; border-left: 4px solid #2563eb; }
.feedback-dialog-tip strong { display: block; color: #1d4ed8; font-size: 13px; }
.feedback-dialog-tip span { display: block; margin-top: 3px; color: #64748b; font-size: 11px; line-height: 1.6; }
.feedback-detail-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; color: #94a3b8; font-size: 11px; }
.feedback-detail-head > div { display: flex; gap: 6px; }
.feedback-detail h3 { margin: 14px 0 11px; color: #1e293b; font-size: 20px; line-height: 1.45; }
.feedback-detail-content, .feedback-detail-reply { padding: 13px 14px; border-radius: 9px; }
.feedback-detail-content { background: #f8fafc; border: 1px solid #e2e8f0; }
.feedback-detail label { display: block; margin-bottom: 6px; color: #64748b; font-size: 11px; font-weight: 700; }
.feedback-detail p { margin: 0; color: #334155; font-size: 13px; line-height: 1.85; white-space: pre-wrap; }
.feedback-detail-meta { display: grid; grid-template-columns: repeat(3,minmax(0,1fr)); gap: 8px; margin-top: 11px; }
.feedback-detail-meta > div { padding: 8px 10px; border: 1px solid #e2e8f0; border-radius: 7px; }
.feedback-detail-meta span { display: block; color: #94a3b8; font-size: 10px; }
.feedback-detail-meta strong { display: block; margin-top: 2px; color: #334155; font-size: 12px; word-break: break-word; }
.feedback-progress { display: flex; align-items: flex-start; margin: 18px 4px 15px; }
.progress-step { position: relative; flex: 1; text-align: center; color: #94a3b8; font-size: 11px; }
.progress-step::before { content: ''; position: absolute; top: 12px; left: -50%; width: 100%; height: 2px; background: #e2e8f0; }
.progress-step:first-child::before { display: none; }
.progress-step i { position: relative; z-index: 1; width: 25px; height: 25px; margin: 0 auto 5px; border-radius: 50%; display: grid; place-items: center; background: #e2e8f0; color: #64748b; font-style: normal; font-weight: 700; }
.progress-step.done { color: #047857; font-weight: 700; }
.progress-step.done i { background: #10b981; color: #fff; }
.progress-step.done::before { background: #6ee7b7; }
.feedback-detail-reply { margin-top: 8px; background: #ecfdf5; border-left: 4px solid #10b981; }
.feedback-detail-reply label { color: #047857; }
.feedback-detail-reply small { display: block; margin-top: 7px; color: #6b9d8d; font-size: 10px; }
.feedback-no-reply { margin-top: 9px; padding: 11px 13px; border-radius: 8px; background: #fff7ed; color: #9a3412; font-size: 12px; }
.work-table :deep(.el-table__row) { cursor: pointer; }
.work-title-link { padding: 0 0 2px; border: 0; background-color: transparent; background-image: linear-gradient(currentColor, currentColor); background-repeat: no-repeat; background-position: 0 100%; background-size: 0 1px; color: inherit; font: inherit; font-weight: inherit; text-align: left; cursor: pointer; transition: color .18s, background-size .18s; }
.work-title-link:hover { color: #475569; background-size: 100% 1px; }
.work-preview-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; color: #94a3b8; font-size: 11px; }
:global(.work-preview-dialog) { margin-top: 6vh !important; }
:global(.work-preview-dialog .el-dialog__body) { max-height: 68vh; overflow-y: auto; padding-top: 8px; }
.work-progress-block { margin-top: 12px; padding: 11px 12px; border: 1px solid #dbe4ef; border-radius: 9px; background: #f8fafc; }
.work-preview-head > div { display: flex; gap: 6px; }
.work-preview h2 { margin: 13px 0 10px; color: #172b45; font-size: 23px; line-height: 1.45; }
.work-preview-meta { display: flex; flex-wrap: wrap; gap: 7px 18px; padding: 10px 12px; border-radius: 8px; background: #f8fafc; color: #475569; font-size: 12px; }
.work-preview-meta b { margin-right: 6px; color: #94a3b8; font-weight: 500; }
.work-preview-cover { display: block; width: 100%; max-height: 330px; margin-top: 13px; border-radius: 10px; object-fit: cover; background: #eef3f9; }
.work-preview-caption { margin-top: 6px; color: #94a3b8; font-size: 11px; }
.work-preview-block { margin-top: 15px; }
.work-preview-block h4 { margin: 0 0 7px; padding-left: 9px; border-left: 3px solid #2563eb; color: #27384f; font-size: 14px; }
.work-preview-block p { margin: 0 0 9px; color: #475569; font-size: 14px; line-height: 1.85; white-space: pre-wrap; }
.work-source-block a { color: #2563eb; font-size: 12px; word-break: break-all; }
.work-source-block span { color: #94a3b8; font-size: 12px; }
.work-reject-box { margin-top: 15px; padding: 14px; border: 1px solid #fecaca; border-left: 5px solid #ef4444; border-radius: 9px; background: #fff1f2; }
.work-reject-box > div { display: flex; align-items: center; gap: 8px; }
.work-reject-box strong { color: #b91c1c; }
.work-reject-box p { margin: 8px 0 5px; color: #7f1d1d; font-size: 14px; line-height: 1.75; white-space: pre-wrap; }
.work-reject-box small { color: #b45353; font-size: 10px; }
.report-expandable-cell { cursor: pointer; }
.report-expandable-cell span { display: block; white-space: pre-wrap; word-break: break-word; }
.report-expandable-cell span.clamped { display: -webkit-box; -webkit-box-orient: vertical; -webkit-line-clamp: 2; overflow: hidden; }
.report-expandable-cell button { margin-top: 3px; padding: 0; border: 0; background: transparent; color: #2563eb; font-size: 11px; font-weight: 600; cursor: pointer; }
.report-expandable-cell.expanded { padding: 5px 7px; border-radius: 6px; background: #eff6ff; }
.announcement-list { display: flex; flex-direction: column; gap: 11px; }
.announcement-card { display: flex; gap: 14px; padding: 14px; border-radius: 10px; background: #fff; border: 1px solid #fde3af; border-left: 4px solid #d97706; }
.announcement-date { flex-shrink: 0; width: 55px; height: 55px; border-radius: 10px; display: grid; place-items: center; align-content: center; background: #fff7ed; color: #b45309; }
.announcement-date strong { font-size: 21px; line-height: 1; }
.announcement-date span { font-size: 10px; }
.announcement-main { min-width: 0; flex: 1; }
.announcement-main > div { display: flex; align-items: center; gap: 8px; }
.announcement-tag { padding: 2px 6px; border-radius: 4px; background: #fef3c7; color: #92400e; font-size: 9px; font-weight: 700; }
.announcement-main h4 { margin: 0; color: #334155; font-size: 14px; }
.announcement-main p { margin: 7px 0; color: #64748b; font-size: 12px; line-height: 1.7; white-space: pre-wrap; }
.announcement-main small { color: #94a3b8; font-size: 10px; }
.announcement-card.clickable { cursor: pointer; transition: transform .18s, box-shadow .18s, border-color .18s; }
.announcement-card.clickable:hover { transform: translateY(-1px); border-color: #f0c36a; box-shadow: 0 7px 18px rgba(180,83,9,.1); }

.security-overview {
  position: relative;
  margin-bottom: 15px;
  padding: 22px 24px;
  border-radius: 14px;
  overflow: hidden;
  color: #fff;
  background: linear-gradient(120deg,#0d2d55,#1d4ed8 58%,#6d28d9);
  box-shadow: 0 10px 26px rgba(29,78,216,.18);
}
.security-overview.level-high { background: linear-gradient(120deg,#064e3b,#0f766e 58%,#15803d); }
.security-overview.level-medium { background: linear-gradient(120deg,#0d2d55,#1d4ed8 58%,#6d28d9); }
.security-overview.level-low { background: linear-gradient(120deg,#7c2d12,#c2410c 58%,#be123c); }
.security-overview::after { content: ''; position: absolute; right: -70px; top: -90px; width: 260px; height: 260px; border: 34px solid rgba(255,255,255,.06); border-radius: 50%; pointer-events: none; }
.security-score-block { position: relative; z-index: 1; display: flex; align-items: center; gap: 20px; }
.security-ring { flex-shrink: 0; width: 104px; height: 104px; padding: 8px; border-radius: 50%; background: conic-gradient(#fff var(--score),rgba(255,255,255,.16) 0); box-sizing: border-box; }
.security-ring > div { width: 100%; height: 100%; border-radius: 50%; display: grid; place-items: center; align-content: center; background: rgba(8,26,50,.45); }
.security-ring strong { font-size: 27px; line-height: 1; }
.security-ring span { margin-top: 3px; color: rgba(255,255,255,.68); font-size: 10px; }
.security-level-copy { flex: 1; min-width: 0; }
.security-eyebrow { color: rgba(255,255,255,.58); font-size: 9px; font-weight: 800; letter-spacing: 2px; }
.security-level-copy h4 { margin: 5px 0 8px; font-size: 21px; }
.security-progress { max-width: 390px; height: 8px; border-radius: 999px; background: rgba(255,255,255,.17); overflow: hidden; }
.security-progress i { display: block; height: 100%; border-radius: inherit; background: linear-gradient(90deg,#fde68a,#fff); }
.security-level-copy p { margin: 8px 0 0; color: rgba(255,255,255,.73); font-size: 11px; }
.security-facts { position: relative; z-index: 1; margin-top: 18px; padding-top: 15px; display: grid; grid-template-columns: repeat(3,minmax(0,1fr)); gap: 11px; border-top: 1px solid rgba(255,255,255,.14); }
.security-facts > div { padding: 10px 11px; border-radius: 8px; background: rgba(255,255,255,.09); }
.security-facts span { display: block; color: rgba(255,255,255,.58); font-size: 10px; }
.security-facts strong { display: block; margin: 4px 0 2px; font-size: 13px; }
.security-facts strong.normal { color: #bbf7d0; }
.security-facts small { color: rgba(255,255,255,.58); font-size: 9px; }
.security-basis { position: relative; z-index: 1; margin-top: 12px; padding: 10px 12px; border-radius: 8px; background: rgba(4,17,35,.23); }
.security-basis > span { color: #bfdbfe; font-size: 10px; font-weight: 700; }
.security-basis ul { margin: 5px 0 0; padding-left: 17px; display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); gap: 2px 18px; color: rgba(255,255,255,.74); font-size: 10px; line-height: 1.55; }

.security-settings-list { overflow: hidden; border-radius: 11px; border: 1px solid #dbe4ef; background: #fff; box-shadow: 0 4px 14px rgba(15,23,42,.04); }
.security-setting-row { min-height: 78px; padding: 14px 16px; display: flex; align-items: center; gap: 13px; border-bottom: 1px solid #e8edf4; }
.security-setting-row:last-child { border-bottom: none; }
.setting-icon { flex-shrink: 0; width: 40px; height: 40px; border-radius: 11px; display: grid; place-items: center; color: #fff; }
.setting-icon svg { width: 21px; height: 21px; }
.setting-icon.password { background: linear-gradient(135deg,#2563eb,#60a5fa); }
.setting-icon.login { background: linear-gradient(135deg,#7c3aed,#a78bfa); }
.setting-icon.account { background: linear-gradient(135deg,#0f766e,#2dd4bf); }
.setting-copy { flex: 1; min-width: 0; }
.setting-copy strong { display: block; color: #27384f; font-size: 14px; }
.setting-copy span { display: block; margin-top: 3px; color: #64748b; font-size: 12px; }
.setting-copy small { display: block; margin-top: 3px; color: #94a3b8; font-size: 10px; }
.login-records-panel { padding: 8px 16px 12px 69px; background: #f8fafc; border-bottom: 1px solid #e2e8f0; }
.login-record-row { display: grid; grid-template-columns: 12px minmax(0,1fr) auto; align-items: center; gap: 10px; padding: 9px 7px; border-bottom: 1px dashed #dbe4ef; }
.login-record-row:last-child { border-bottom: none; }
.login-result-dot { width: 8px; height: 8px; border-radius: 50%; background: #22c55e; box-shadow: 0 0 0 4px #dcfce7; }
.login-result-dot.failed { background: #ef4444; box-shadow: 0 0 0 4px #fee2e2; }
.login-record-main strong { display: block; color: #334155; font-size: 12px; }
.login-record-main span { display: block; margin-top: 2px; color: #7b8798; font-size: 10px; }
.account-info-panel { padding: 12px 16px 15px 69px; background: #f8fafc; border-bottom: 1px solid #e2e8f0; display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); gap: 9px 18px; }
.account-info-panel div { display: flex; flex-direction: column; gap: 2px; }
.account-info-panel span { color: #94a3b8; font-size: 10px; }
.account-info-panel strong { color: #334155; font-size: 12px; }

.password-dialog-tip { margin-bottom: 15px; padding: 10px 12px; border-radius: 8px; background: #eff6ff; border-left: 3px solid #3b82f6; }
.password-dialog-tip strong { display: block; color: #1d4ed8; font-size: 12px; }
.password-dialog-tip span { display: block; margin-top: 2px; color: #64748b; font-size: 11px; }
.password-form :deep(.el-form-item__content) { display: block; }
.password-strength { margin-top: 8px; padding: 8px 10px; border-radius: 7px; background: #f8fafc; border: 1px solid #e2e8f0; }
.strength-head { display: flex; justify-content: space-between; margin-bottom: 5px; color: #64748b; font-size: 10px; }
.strength-track { height: 6px; border-radius: 999px; background: #e2e8f0; overflow: hidden; }
.strength-track i { display: block; height: 100%; border-radius: inherit; transition: width .2s, background .2s; }
.strength-weak .strength-head strong { color: #dc2626; } .strength-weak .strength-track i { background: #ef4444; }
.strength-medium .strength-head strong { color: #d97706; } .strength-medium .strength-track i { background: #f59e0b; }
.strength-strong .strength-head strong { color: #15803d; } .strength-strong .strength-track i { background: #22c55e; }
.password-rules { margin: 7px 0 0; padding: 0; list-style: none; display: flex; flex-wrap: wrap; gap: 5px 10px; }
.password-rules li { color: #94a3b8; font-size: 10px; }
.password-rules li::before { content: '○ '; }
.password-rules li.pass { color: #15803d; }
.password-rules li.pass::before { content: '✓ '; }
.password-mismatch { margin-top: 5px; color: #dc2626; font-size: 11px; }
.password-match { margin-top: 5px; color: #15803d; font-size: 11px; }
.password-error { margin-left: 96px; }

.notification-detail-top { display: flex; align-items: center; gap: 8px; }
.review-result-badge { padding: 4px 9px; border-radius: 999px; font-size: 11px; font-weight: 800; }
.review-result-badge.approved { color: #166534; background: #dcfce7; }
.review-result-badge.rejected { color: #b91c1c; background: #fee2e2; }
.review-result-badge.offline { color: #475569; background: #e2e8f0; }
.notification-detail h3 { margin: 13px 0 8px; color: #1e293b; font-size: 18px; line-height: 1.45; }
.notification-detail-content { margin: 0 0 13px; padding: 11px 12px; border-radius: 8px; background: #f8fafc; color: #475569; font-size: 13px; line-height: 1.75; }
.notification-detail-grid { display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); gap: 8px 12px; }
.notification-detail-grid > div { padding: 8px 10px; border: 1px solid #e2e8f0; border-radius: 7px; }
.notification-detail-grid span { display: block; color: #94a3b8; font-size: 10px; } .notification-detail-grid strong { display: block; margin-top: 2px; color: #334155; font-size: 12px; }
.notification-review-comment { margin-top: 11px; padding: 11px 12px; border-radius: 8px; }
.notification-review-comment.rejected { background: #fff1f2; border-left: 4px solid #ef4444; }
.notification-review-comment.approved { background: #ecfdf5; border-left: 4px solid #22c55e; }
.notification-review-comment span { font-size: 10px; font-weight: 800; } .notification-review-comment.rejected span { color: #b91c1c; } .notification-review-comment.approved span { color: #15803d; }
.notification-review-comment p { margin: 5px 0 0; color: #334155; font-size: 13px; line-height: 1.7; white-space: pre-wrap; }

.announcement-detail-meta { display: flex; flex-wrap: wrap; align-items: center; gap: 6px 12px; color: #64748b; font-size: 11px; }
.announcement-detail h3 { margin: 15px 0 13px; color: #172b45; font-size: 20px; line-height: 1.45; }
.announcement-full-content { padding: 4px 2px; }
.announcement-full-content p { margin: 0 0 12px; color: #334155; font-size: 14px; line-height: 1.95; text-indent: 2em; }
.announcement-sign { margin-top: 16px; padding-top: 11px; border-top: 1px dashed #dbe4ef; color: #64748b; font-size: 12px; line-height: 1.7; text-align: right; }
.import-source-link { color: #2563eb; text-decoration: none; } .import-source-link:hover { text-decoration: underline; }

@media (max-width: 900px) {
  .chart-grid {
    grid-template-columns: 1fr;
  }

  .profile-shell {
    flex-direction: column;
  }

  .profile-sidebar {
    width: 100%;
    position: static;
  }

  .profile-menu {
    display: flex;
    flex-wrap: wrap;
  }

  .profile-menu :deep(.el-menu-item) {
    flex: 1 1 45%;
  }

  .history-item,
  .follow-item {
    flex-direction: column;
  }

  .history-item img,
  .follow-item img {
    width: 100%;
    height: 180px;
  }
}

@media (max-width: 600px) {
  .feedback-overview-grid { grid-template-columns: 1fr; }
  .feedback-detail-meta { grid-template-columns: 1fr; }
  .feedback-card-foot, .feedback-detail-head { align-items: flex-start; flex-direction: column; }
  .page-header {
    flex-direction: column;
  }

  .todo-item {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>

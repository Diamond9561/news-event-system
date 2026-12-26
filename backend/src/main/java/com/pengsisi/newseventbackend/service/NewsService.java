package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.common.PageResult;
import com.pengsisi.newseventbackend.dto.EditorStatsVO;
import com.pengsisi.newseventbackend.dto.EditorWorkVO;
import com.pengsisi.newseventbackend.dto.EditorWorksVO;
import com.pengsisi.newseventbackend.dto.NewsBriefVO;
import com.pengsisi.newseventbackend.dto.NewsSaveRequest;
import com.pengsisi.newseventbackend.dto.NewsTrendVO;
import com.pengsisi.newseventbackend.dto.NewsVO;
import com.pengsisi.newseventbackend.dto.StatCountVO;
import com.pengsisi.newseventbackend.entity.*;
import com.pengsisi.newseventbackend.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NewsService {

    private final NewsMapper newsMapper;
    private final NewsSourceMapper newsSourceMapper;
    private final EventMapper eventMapper;
    private final NewsCategoryMapper newsCategoryMapper;
    private final TagMapper tagMapper;
    private final NewsTagMapper newsTagMapper;
    private final OperationLogService operationLogService;
    private final NewsImportRecordMapper newsImportRecordMapper;
    private final ReviewRecordMapper reviewRecordMapper;
    private final SysUserMapper sysUserMapper;
    private final ViewHistoryService viewHistoryService;
    private final NotificationService notificationService;
    private final SensitiveWordService sensitiveWordService;
    private final NewsVersionService newsVersionService;
    private final AttachmentService attachmentService;
    private final UserLikeMapper userLikeMapper;
    private final NewsCommentMapper newsCommentMapper;

    public PageResult<NewsVO> pageList(
            long pageNum, long pageSize,
            String keyword, String status,
            Long eventId, String region,
            Long categoryId,
            Long tagId, Long sourceId,
            LocalDate startDate, LocalDate endDate,
            String sort,
            boolean frontOnly,
            String currentRoleCode
    ) {
        LambdaQueryWrapper<News> wrapper = new LambdaQueryWrapper<>();

        boolean canSeeAll = "EDITOR".equals(currentRoleCode)
                || "REVIEWER".equals(currentRoleCode)
                || "ADMIN".equals(currentRoleCode)
                || "ANALYST".equals(currentRoleCode);

        if (frontOnly) {
            wrapper.eq(News::getStatus, "published")
                    .isNotNull(News::getCoverImage)
                    .ne(News::getCoverImage, "")
                    .notLike(News::getCoverImage, "/images/demo/category-%");
        } else if (canSeeAll) {
            if (StringUtils.hasText(status)) {
                wrapper.eq(News::getStatus, status);
            }
        } else {
            wrapper.eq(News::getStatus, "published");
        }

        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(News::getTitle, keyword).or().like(News::getSummary, keyword));
        }
        if (eventId != null) {
            wrapper.eq(News::getEventId, eventId);
        }
        if (StringUtils.hasText(region)) {
            wrapper.eq(News::getRegion, region);
        }
        if (categoryId != null) {
            wrapper.eq(News::getCategoryId, categoryId);
        }
        if (tagId != null) {
            List<Long> newsIds = newsTagMapper.selectList(
                            new LambdaQueryWrapper<NewsTag>().eq(NewsTag::getTagId, tagId)
                    ).stream()
                    .map(NewsTag::getNewsId)
                    .distinct()
                    .toList();
            if (newsIds.isEmpty()) {
                return new PageResult<>(Collections.emptyList(), 0L, pageNum, pageSize);
            }
            wrapper.in(News::getId, newsIds);
        }
        if (sourceId != null) {
            wrapper.eq(News::getSourceId, sourceId);
        }
        if (startDate != null) {
            wrapper.ge(News::getPublishTime, startDate.atStartOfDay());
        }
        if (endDate != null) {
            wrapper.lt(News::getPublishTime, endDate.plusDays(1).atStartOfDay());
        }

        boolean chinaFirst = "china".equalsIgnoreCase(sort)
                || frontOnly
                || (!"oldest".equalsIgnoreCase(sort) && !canSeeAll);
        if (chinaFirst) {
            wrapper.last("ORDER BY (region = '中国') DESC, publish_time DESC, id DESC");
        } else if ("oldest".equalsIgnoreCase(sort)) {
            wrapper.orderByAsc(News::getPublishTime).orderByAsc(News::getId);
        } else {
            wrapper.orderByDesc(News::getPublishTime).orderByDesc(News::getId);
        }

        Page<News> page = newsMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<NewsVO> records = page.getRecords().stream().map(this::toVO).toList();

        return new PageResult<>(records, page.getTotal(), pageNum, pageSize);
    }

    public EditorStatsVO editorStats(Long editorId) {
        EditorStatsVO vo = new EditorStatsVO();
        vo.setDraftCount(countByStatus(editorId, "draft"));
        vo.setPendingCount(countByStatus(editorId, "pending"));
        vo.setRejectedCount(countByStatus(editorId, "rejected"));
        vo.setPublishedCount(countByStatus(editorId, "published"));
        vo.setTotalPublishedCount(vo.getPublishedCount());
        vo.setOfflineCount(countByStatus(editorId, "offline"));
        long importedTotal = newsImportRecordMapper.selectList(
                new LambdaQueryWrapper<NewsImportRecord>().eq(NewsImportRecord::getEditorId, editorId)
        ).stream().mapToLong(r -> r.getImportedRows() == null ? 0 : r.getImportedRows()).sum();
        vo.setImportedTotalCount(importedTotal);

        List<News> editorNews = newsMapper.selectList(
                new LambdaQueryWrapper<News>().eq(News::getCreateBy, editorId)
        );
        List<Long> newsIds = editorNews.stream().map(News::getId).toList();
        long approveCount = 0L;
        long rejectCount = 0L;
        if (!newsIds.isEmpty()) {
            List<ReviewRecord> records = reviewRecordMapper.selectList(
                    new LambdaQueryWrapper<ReviewRecord>()
                            .in(ReviewRecord::getNewsId, newsIds)
                            .in(ReviewRecord::getAction, "approve", "reject")
            );
            approveCount = records.stream().filter(r -> "approve".equals(r.getAction())).count();
            rejectCount = records.stream().filter(r -> "reject".equals(r.getAction())).count();
        }
        long reviewed = approveCount + rejectCount;
        vo.setApprovalRate(reviewed > 0 ? Math.round(approveCount * 1000.0 / reviewed) / 10.0 : 0.0);
        vo.setReviewRejectCount(rejectCount);

        ZoneId zone = ZoneId.of("Asia/Shanghai");
        LocalDate today = LocalDate.now(zone);
        LocalDateTime monthStart = today.withDayOfMonth(1).atStartOfDay();
        LocalDateTime nextMonthStart = today.withDayOfMonth(1).plusMonths(1).atStartOfDay();
        vo.setMonthPublishedCount(editorNews.stream()
                .filter(n -> "published".equals(n.getStatus()))
                .map(News::getPublishTime)
                .filter(t -> t != null && !t.isBefore(monthStart) && t.isBefore(nextMonthStart))
                .count());
        vo.setCategoryDistribution(buildCategoryDistribution(editorNews));
        vo.setTrend(buildEditorTrend(editorNews, 7));
        vo.setTrend30(buildEditorTrend(editorNews, 30));
        return vo;
    }

    public EditorWorksVO editorWorks(Long editorId) {
        List<News> editorNews = newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .eq(News::getCreateBy, editorId)
                        .orderByDesc(News::getUpdateTime)
                        .orderByDesc(News::getId)
        );
        EditorWorksVO vo = new EditorWorksVO();
        vo.setDraft(new ArrayList<>());
        vo.setPending(new ArrayList<>());
        vo.setRejected(new ArrayList<>());
        vo.setPublished(new ArrayList<>());
        for (News news : editorNews) {
            EditorWorkVO item = toEditorWork(news);
            if ("draft".equals(news.getStatus())) {
                vo.getDraft().add(item);
            } else if ("pending".equals(news.getStatus())) {
                vo.getPending().add(item);
            } else if ("rejected".equals(news.getStatus())) {
                vo.getRejected().add(item);
            } else if ("published".equals(news.getStatus())) {
                vo.getPublished().add(item);
            }
        }
        return vo;
    }

    private EditorWorkVO toEditorWork(News news) {
        EditorWorkVO vo = new EditorWorkVO();
        vo.setId(news.getId());
        vo.setTitle(news.getTitle());
        vo.setSummary(news.getSummary());
        vo.setStatus(news.getStatus());
        vo.setCoverImage(news.getCoverImage());
        vo.setUpdateTime(news.getUpdateTime());
        if (news.getCategoryId() != null) {
            NewsCategory category = newsCategoryMapper.selectById(news.getCategoryId());
            if (category != null) {
                vo.setCategoryName(category.getCategoryName());
            }
        }
        if (news.getEventId() != null) {
            Event event = eventMapper.selectById(news.getEventId());
            if (event != null) {
                vo.setEventName(event.getEventName());
            }
        }
        return vo;
    }

    private List<NewsTrendVO> buildEditorTrend(List<News> editorNews, int days) {
        ZoneId zone = ZoneId.of("Asia/Shanghai");
        LocalDate today = LocalDate.now(zone);
        LocalDate start = today.minusDays(days - 1L);
        LocalDateTime startTime = start.atStartOfDay();
        LocalDateTime endExclusive = today.plusDays(1).atStartOfDay();
        Map<LocalDate, Long> dayCount = editorNews.stream()
                .filter(n -> "published".equals(n.getStatus()))
                .map(News::getPublishTime)
                .filter(time -> time != null && !time.isBefore(startTime) && time.isBefore(endExclusive))
                .collect(Collectors.groupingBy(LocalDateTime::toLocalDate, Collectors.counting()));
        List<NewsTrendVO> trend = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            LocalDate day = start.plusDays(i);
            trend.add(new NewsTrendVO(day.toString(), dayCount.getOrDefault(day, 0L)));
        }
        return trend;
    }

    private List<StatCountVO> buildCategoryDistribution(List<News> editorNews) {
        Map<Long, Long> counts = editorNews.stream()
                .filter(n -> "published".equals(n.getStatus()) && n.getCategoryId() != null)
                .collect(Collectors.groupingBy(News::getCategoryId, Collectors.counting()));
        if (counts.isEmpty()) {
            return List.of();
        }
        List<NewsCategory> categories = newsCategoryMapper.selectList(
                new LambdaQueryWrapper<NewsCategory>().orderByAsc(NewsCategory::getSortOrder).orderByAsc(NewsCategory::getId)
        );
        List<StatCountVO> result = new ArrayList<>();
        for (NewsCategory category : categories) {
            long count = counts.getOrDefault(category.getId(), 0L);
            if (count > 0) {
                result.add(new StatCountVO(category.getCategoryName(), count));
            }
        }
        return result;
    }

    private Long countByStatus(Long editorId, String status) {
        return newsMapper.selectCount(
                new LambdaQueryWrapper<News>()
                        .eq(News::getCreateBy, editorId)
                        .eq(News::getStatus, status)
        );
    }

    public NewsVO detail(Long id, String currentRoleCode, Long currentUserId) {
        News news = newsMapper.selectById(id);
        if (news == null) {
            throw new BizException(404, "新闻不存在");
        }

        boolean canSeeAll = "EDITOR".equals(currentRoleCode)
                || "REVIEWER".equals(currentRoleCode)
                || "ADMIN".equals(currentRoleCode)
                || "ANALYST".equals(currentRoleCode);

        if (!canSeeAll && !"published".equals(news.getStatus())) {
            throw new BizException(404, "新闻不存在");
        }

        int nextViewCount = (news.getViewCount() == null ? 0 : news.getViewCount()) + 1;
        newsMapper.update(null, new LambdaUpdateWrapper<News>()
                .eq(News::getId, id)
                .setSql("view_count = COALESCE(view_count, 0) + 1"));
        news.setViewCount(nextViewCount);
        viewHistoryService.record(currentUserId, "NEWS", id);
        NewsVO vo = toVO(news);
        vo.setLiked(currentUserId != null && userLikeMapper.selectCount(
                new LambdaQueryWrapper<UserLike>()
                        .eq(UserLike::getUserId, currentUserId)
                        .eq(UserLike::getTargetType, "NEWS")
                        .eq(UserLike::getTargetId, id)) > 0);
        vo.setRelatedNews(buildRelatedNews(news));
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(NewsSaveRequest req, Long currentUserId) {
        String url = req.getSourceUrl().trim();
        Long count = newsMapper.selectCount(
                new LambdaQueryWrapper<News>().eq(News::getSourceUrl, url)
        );
        if (count > 0) {
            throw new BizException(409, "该原文链接已存在，请勿重复录入");
        }
        validateCategory(req.getCategoryId());
        sensitiveWordService.checkText(req.getTitle() + "\n" + req.getSummary() + "\n" + req.getContent());

        News news = new News();
        news.setTitle(req.getTitle().trim());
        news.setSummary(req.getSummary());
        news.setKeyPoints(req.getKeyPoints());
        news.setContent(req.getContent());
        news.setCoverImage(req.getCoverImage());
        news.setContentImage(req.getContentImage());
        news.setContentImageCaption(req.getContentImageCaption());
        news.setContentImageCredit(req.getContentImageCredit());
        news.setImageCaption(req.getImageCaption());
        news.setImageCredit(req.getImageCredit());
        news.setSourceId(req.getSourceId());
        news.setSourceUrl(url);
        news.setPublishTime(req.getPublishTime());
        news.setEventId(req.getEventId());
        news.setCategoryId(req.getCategoryId());
        news.setRegion(req.getRegion());
        news.setStatus("draft");
        news.setCreateBy(currentUserId);
        news.setViewCount(0);

        newsMapper.insert(news);
        saveNewsTags(news.getId(), req.getTagIds());
        newsVersionService.snapshot(news, currentUserId, "创建稿件初始版本");
        return news.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, NewsSaveRequest req, Long currentUserId) {
        News news = newsMapper.selectById(id);
        if (news == null) {
            throw new BizException(404, "新闻不存在");
        }
        if (!"draft".equals(news.getStatus()) && !"rejected".equals(news.getStatus())) {
            throw new BizException(409, "只有草稿或已驳回状态的新闻可以修改");
        }

        String url = req.getSourceUrl().trim();
        Long count = newsMapper.selectCount(
                new LambdaQueryWrapper<News>()
                        .eq(News::getSourceUrl, url)
                        .ne(News::getId, id)
        );
        if (count > 0) {
            throw new BizException(409, "该原文链接已存在，请勿重复录入");
        }
        validateCategory(req.getCategoryId());
        sensitiveWordService.checkText(req.getTitle() + "\n" + req.getSummary() + "\n" + req.getContent());
        newsVersionService.snapshot(news, currentUserId, "编辑保存自动生成版本");

        news.setTitle(req.getTitle().trim());
        news.setSummary(req.getSummary());
        news.setKeyPoints(req.getKeyPoints());
        news.setContent(req.getContent());
        news.setCoverImage(req.getCoverImage());
        news.setContentImage(req.getContentImage());
        news.setContentImageCaption(req.getContentImageCaption());
        news.setContentImageCredit(req.getContentImageCredit());
        news.setImageCaption(req.getImageCaption());
        news.setImageCredit(req.getImageCredit());
        news.setSourceId(req.getSourceId());
        news.setSourceUrl(url);
        news.setPublishTime(req.getPublishTime());
        news.setEventId(req.getEventId());
        news.setCategoryId(req.getCategoryId());
        news.setRegion(req.getRegion());
        newsMapper.updateById(news);

        newsTagMapper.delete(
                new LambdaQueryWrapper<NewsTag>().eq(NewsTag::getNewsId, id)
        );
        saveNewsTags(id, req.getTagIds());
    }

    @Transactional(rollbackFor = Exception.class)
    public void submit(Long newsId, Long currentUserId) {
        News news = newsMapper.selectById(newsId);
        if (news == null) {
            throw new BizException(404, "新闻不存在");
        }
        if (!"draft".equals(news.getStatus()) && !"rejected".equals(news.getStatus())) {
            throw new BizException(409, "只有草稿或已驳回的新闻可以提交审核");
        }
        sensitiveWordService.checkText(news.getTitle() + "\n" + news.getSummary() + "\n" + news.getContent());
        boolean resubmitted = "rejected".equals(news.getStatus());
        news.setStatus("pending");
        news.setSubmitTime(LocalDateTime.now());
        newsMapper.updateById(news);
        ReviewRecord reviewRecord = new ReviewRecord();
        reviewRecord.setNewsId(newsId);
        reviewRecord.setReviewerId(currentUserId);
        reviewRecord.setAction(resubmitted ? "resubmit" : "submit");
        reviewRecord.setComment(resubmitted ? "已按审核意见修改并重新提交审核" : "编辑完成稿件并提交审核");
        reviewRecordMapper.insert(reviewRecord);
        operationLogService.log(currentUserId, "NEWS_SUBMIT", "NEWS", newsId, news.getTitle(), "提交新闻审核");
        notificationService.notifyRole("REVIEWER", resubmitted ? "NEWS_RESUBMITTED" : "NEWS_SUBMITTED",
                resubmitted ? "稿件重新提交" : "新稿件待审核",
                "《" + news.getTitle() + "》已" + (resubmitted ? "重新" : "") + "提交审核，请及时处理。",
                "NEWS", newsId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void offline(Long newsId, Long reviewerId) {
        News news = newsMapper.selectById(newsId);
        if (news == null) {
            throw new BizException(404, "新闻不存在");
        }
        if (!"published".equals(news.getStatus())) {
            throw new BizException(409, "只有已发布的新闻可以下线");
        }
        news.setStatus("offline");
        news.setReviewerId(reviewerId);
        newsMapper.updateById(news);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long newsId, Long currentUserId) {
        News news = newsMapper.selectById(newsId);
        if (news == null) {
            throw new BizException(404, "新闻不存在");
        }
        if (!"draft".equals(news.getStatus()) && !"rejected".equals(news.getStatus())) {
            throw new BizException(409, "只有草稿或已驳回的新闻可以删除");
        }
        attachmentService.deleteByNews(newsId);
        newsTagMapper.delete(new LambdaQueryWrapper<NewsTag>().eq(NewsTag::getNewsId, newsId));
        userLikeMapper.delete(new LambdaQueryWrapper<UserLike>()
                .eq(UserLike::getTargetType, "NEWS").eq(UserLike::getTargetId, newsId));
        newsMapper.deleteById(newsId);
        operationLogService.log(currentUserId, "NEWS_DELETE", "NEWS", newsId, news.getTitle(), "删除新闻并清理附件");
    }

    public NewsVO toVO(News news) {
        NewsVO vo = new NewsVO();
        vo.setId(news.getId());
        vo.setTitle(news.getTitle());
        vo.setSummary(news.getSummary());
        vo.setKeyPoints(news.getKeyPoints());
        vo.setContent(news.getContent());
        vo.setCoverImage(news.getCoverImage());
        vo.setContentImage(news.getContentImage());
        vo.setContentImageCaption(news.getContentImageCaption());
        vo.setContentImageCredit(news.getContentImageCredit());
        vo.setImageCaption(news.getImageCaption());
        vo.setImageCredit(news.getImageCredit());
        vo.setSourceId(news.getSourceId());
        vo.setSourceUrl(news.getSourceUrl());
        vo.setEventId(news.getEventId());
        vo.setRegion(news.getRegion());
        vo.setStatus(news.getStatus());
        vo.setReviewerId(news.getReviewerId());
        vo.setSubmitTime(news.getSubmitTime());
        vo.setCreateBy(news.getCreateBy());
        vo.setViewCount(news.getViewCount() == null ? 0 : news.getViewCount());
        vo.setLikeCount(userLikeMapper.selectCount(
                new LambdaQueryWrapper<UserLike>()
                        .eq(UserLike::getTargetType, "NEWS").eq(UserLike::getTargetId, news.getId())));
        vo.setCommentCount(newsCommentMapper.selectCount(
                new LambdaQueryWrapper<NewsComment>()
                        .eq(NewsComment::getNewsId, news.getId()).eq(NewsComment::getAuditStatus, "approved")));
        vo.setPublishTime(news.getPublishTime());
        vo.setCreateTime(news.getCreateTime());
        vo.setUpdateTime(news.getUpdateTime());

        if (news.getCreateBy() != null) {
            SysUser submitter = sysUserMapper.selectById(news.getCreateBy());
            if (submitter != null) {
                vo.setSubmitterName(StringUtils.hasText(submitter.getRealName())
                        ? submitter.getRealName() : submitter.getUsername());
            }
        }
        Event currentEvent = null;
        if (news.getEventId() != null) {
            currentEvent = eventMapper.selectById(news.getEventId());
            if (currentEvent != null) {
                vo.setEventName(currentEvent.getEventName());
            }
        }
        if (news.getSubmitTime() != null) {
            long minutes = Math.max(0, Duration.between(news.getSubmitTime(), LocalDateTime.now()).toMinutes());
            vo.setWaitingHours(Math.round(minutes / 6.0) / 10.0);
            boolean high = (currentEvent != null && "high".equals(currentEvent.getFocusLevel())) || minutes >= 48 * 60;
            boolean middle = minutes >= 24 * 60;
            vo.setPriority(high ? "高" : middle ? "中" : "普通");
        }

        if (news.getSourceId() != null) {
            NewsSource source = newsSourceMapper.selectById(news.getSourceId());
            if (source != null) {
                vo.setSourceName(source.getSourceName());
            }
        }
        vo.setCategoryId(news.getCategoryId());
        if (news.getCategoryId() != null) {
            NewsCategory category = newsCategoryMapper.selectById(news.getCategoryId());
            if (category != null) {
                vo.setCategoryName(category.getCategoryName());
            }
        }

        List<NewsTag> relations = newsTagMapper.selectList(
                new LambdaQueryWrapper<NewsTag>().eq(NewsTag::getNewsId, news.getId())
        );
        if (relations.isEmpty()) {
            vo.setTags(Collections.emptyList());
        } else {
            List<Long> tagIds = relations.stream().map(NewsTag::getTagId).toList();
            List<Tag> tags = tagMapper.selectBatchIds(tagIds);
            vo.setTags(tags);
        }
        vo.setAttachments(attachmentService.listByNews(news.getId()));
        return vo;
    }

    private List<NewsBriefVO> buildRelatedNews(News current) {
        LambdaQueryWrapper<News> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(News::getStatus, "published")
                .ne(News::getId, current.getId())
                .isNotNull(News::getCoverImage)
                .ne(News::getCoverImage, "")
                .notLike(News::getCoverImage, "/images/demo/category-%");
        if (current.getCategoryId() != null && current.getEventId() != null) {
            wrapper.and(w -> w.eq(News::getCategoryId, current.getCategoryId())
                    .or().eq(News::getEventId, current.getEventId()));
        } else if (current.getCategoryId() != null) {
            wrapper.eq(News::getCategoryId, current.getCategoryId());
        } else if (current.getEventId() != null) {
            wrapper.eq(News::getEventId, current.getEventId());
        }
        wrapper.orderByDesc(News::getPublishTime).orderByDesc(News::getId).last("LIMIT 16");
        java.util.Set<String> usedCovers = new java.util.HashSet<>();
        return newsMapper.selectList(wrapper).stream()
                .filter(item -> usedCovers.add(item.getCoverImage()))
                .limit(4)
                .map(this::toBrief).toList();
    }

    public NewsBriefVO toBrief(News news) {
        NewsBriefVO brief = new NewsBriefVO();
        brief.setId(news.getId());
        brief.setTitle(news.getTitle());
        brief.setSummary(news.getSummary());
        brief.setSourceUrl(news.getSourceUrl());
        brief.setCoverImage(news.getCoverImage());
        brief.setPublishTime(news.getPublishTime());
        brief.setViewCount(news.getViewCount() == null ? 0 : news.getViewCount());
        brief.setLikeCount(userLikeMapper.selectCount(
                new LambdaQueryWrapper<UserLike>()
                        .eq(UserLike::getTargetType, "NEWS").eq(UserLike::getTargetId, news.getId())));
        brief.setCommentCount(newsCommentMapper.selectCount(
                new LambdaQueryWrapper<NewsComment>()
                        .eq(NewsComment::getNewsId, news.getId()).eq(NewsComment::getAuditStatus, "approved")));
        if (news.getSourceId() != null) {
            NewsSource source = newsSourceMapper.selectById(news.getSourceId());
            if (source != null) {
                brief.setSourceName(source.getSourceName());
            }
        }
        if (news.getCategoryId() != null) {
            NewsCategory category = newsCategoryMapper.selectById(news.getCategoryId());
            if (category != null) {
                brief.setCategoryName(category.getCategoryName());
            }
        }
        return brief;
    }

    private void validateCategory(Long categoryId) {
        if (categoryId == null || newsCategoryMapper.selectById(categoryId) == null) {
            throw new BizException(400, "请选择有效的新闻分类");
        }
    }

    private void saveNewsTags(Long newsId, List<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }
        for (Long tagId : tagIds) {
            NewsTag nt = new NewsTag();
            nt.setNewsId(newsId);
            nt.setTagId(tagId);
            newsTagMapper.insert(nt);
        }
    }
}

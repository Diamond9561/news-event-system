package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.common.PageResult;
import com.pengsisi.newseventbackend.dto.NewsTrendVO;
import com.pengsisi.newseventbackend.dto.StatCountVO;
import com.pengsisi.newseventbackend.dto.NewsVO;
import com.pengsisi.newseventbackend.dto.ReviewRecordVO;
import com.pengsisi.newseventbackend.dto.ReviewStatsVO;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsCategory;
import com.pengsisi.newseventbackend.entity.ReviewRecord;
import com.pengsisi.newseventbackend.entity.SysUser;
import com.pengsisi.newseventbackend.mapper.NewsCategoryMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.ReviewRecordMapper;
import com.pengsisi.newseventbackend.mapper.SysUserMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final NewsMapper newsMapper;
    private final NewsCategoryMapper newsCategoryMapper;
    private final ReviewRecordMapper reviewRecordMapper;
    private final SysUserMapper sysUserMapper;
    private final NewsService newsService;
    private final OperationLogService operationLogService;
    private final NotificationService notificationService;

    public List<NewsVO> pendingList() {
        List<News> list = newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .eq(News::getStatus, "pending")
                        .orderByDesc(News::getUpdateTime)
                        .orderByDesc(News::getId)
        );
        return list.stream().map(newsService::toVO).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public void approve(Long newsId, Long reviewerId) {
        approve(newsId, reviewerId, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public void approve(Long newsId, Long reviewerId, String comment) {
        News news = newsMapper.selectById(newsId);
        if (news == null) {
            throw new BizException(404, "新闻不存在");
        }
        if (!"pending".equals(news.getStatus())) {
            throw new BizException(409, "只有待审核状态的新闻才能通过审核");
        }

        news.setStatus("published");
        news.setReviewerId(reviewerId);
        if (news.getPublishTime() == null) {
            news.setPublishTime(LocalDateTime.now());
        }
        newsMapper.updateById(news);

        String opinion = StringUtils.hasText(comment) ? comment.trim() : "审核通过";
        saveRecord(newsId, reviewerId, "approve", opinion);
        operationLogService.log(reviewerId, "REVIEW_APPROVE", "NEWS", newsId, news.getTitle(), opinion);
        operationLogService.log(reviewerId, "NEWS_PUBLISH", "NEWS", newsId, news.getTitle(), "新闻发布");
        SysUser reviewer = sysUserMapper.selectById(reviewerId);
        String reviewerName = reviewer != null
                ? (StringUtils.hasText(reviewer.getRealName()) ? reviewer.getRealName() : reviewer.getUsername())
                : "审核编辑";
        notificationService.create(news.getCreateBy(), "REVIEW_APPROVED", "稿件审核通过",
                "《" + news.getTitle() + "》已通过审核并发布。审核人：" + reviewerName + "，通过时间："
                        + LocalDateTime.now().toString().replace('T', ' ').substring(0, 16) + "，意见：" + opinion,
                "NEWS", newsId);
        notificationService.notifyFollowers(news);
    }

    @Transactional(rollbackFor = Exception.class)
    public void reject(Long newsId, Long reviewerId, String comment) {
        News news = newsMapper.selectById(newsId);
        if (news == null) {
            throw new BizException(404, "新闻不存在");
        }
        if (!"pending".equals(news.getStatus())) {
            throw new BizException(409, "只有待审核状态的新闻才能驳回");
        }

        news.setStatus("rejected");
        news.setReviewerId(reviewerId);
        newsMapper.updateById(news);

        saveRecord(newsId, reviewerId, "reject", comment);
        operationLogService.log(reviewerId, "REVIEW_REJECT", "NEWS", newsId, news.getTitle(),
                comment != null && !comment.isBlank() ? comment : "审核驳回");
        notificationService.create(news.getCreateBy(), "REVIEW_REJECTED", "稿件被驳回",
                "《" + news.getTitle() + "》被驳回，意见：" + (comment != null && !comment.isBlank() ? comment : "请修改后重新提交"),
                "NEWS", newsId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void offline(Long newsId, Long reviewerId, String comment) {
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

        saveRecord(newsId, reviewerId, "offline", comment != null && !comment.isBlank() ? comment : "下线");
        operationLogService.log(reviewerId, "NEWS_OFFLINE", "NEWS", newsId, news.getTitle(),
                comment != null && !comment.isBlank() ? comment : "新闻下线");
        notificationService.create(news.getCreateBy(), "NEWS_OFFLINE", "稿件已下线",
                "《" + news.getTitle() + "》已下线，原因：" + (comment != null && !comment.isBlank() ? comment : "审核处理"),
                "NEWS", newsId);
    }

    public ReviewStatsVO stats(Long reviewerId) {
        ReviewStatsVO vo = new ReviewStatsVO();
        vo.setPendingCount(newsMapper.selectCount(
                new LambdaQueryWrapper<News>().eq(News::getStatus, "pending")
        ));
        vo.setPublishedCount(newsMapper.selectCount(
                new LambdaQueryWrapper<News>().eq(News::getStatus, "published")
        ));
        List<ReviewRecord> records = reviewRecordMapper.selectList(
                new LambdaQueryWrapper<ReviewRecord>()
                        .eq(ReviewRecord::getReviewerId, reviewerId)
                        .in(ReviewRecord::getAction, List.of("approve", "reject", "offline"))
                        .orderByDesc(ReviewRecord::getCreateTime)
                        .orderByDesc(ReviewRecord::getId)
        );
        long approve = records.stream().filter(r -> "approve".equals(r.getAction())).count();
        long reject = records.stream().filter(r -> "reject".equals(r.getAction())).count();
        long offline = records.stream().filter(r -> "offline".equals(r.getAction())).count();
        vo.setMyApproveCount(approve);
        vo.setMyRejectCount(reject);
        vo.setMyOfflineCount(offline);
        vo.setMyTotalCount((long) records.size());
        long reviewed = approve + reject;
        vo.setApprovalRate(reviewed > 0 ? Math.round(approve * 1000.0 / reviewed) / 10.0 : 0.0);
        vo.setRejectRate(reviewed > 0 ? Math.round(reject * 1000.0 / reviewed) / 10.0 : 0.0);

        ZoneId zone = ZoneId.of("Asia/Shanghai");
        LocalDate today = LocalDate.now(zone);
        LocalDateTime monthStart = today.withDayOfMonth(1).atStartOfDay();
        LocalDateTime nextMonthStart = today.withDayOfMonth(1).plusMonths(1).atStartOfDay();
        vo.setMonthTotalCount(records.stream()
                .map(ReviewRecord::getCreateTime)
                .filter(t -> t != null && !t.isBefore(monthStart) && t.isBefore(nextMonthStart))
                .count());

        List<Long> newsIds = records.stream().map(ReviewRecord::getNewsId).distinct().toList();
        Map<Long, News> newsMap = newsIds.isEmpty() ? Collections.emptyMap()
                : newsMapper.selectBatchIds(newsIds).stream().collect(Collectors.toMap(News::getId, Function.identity()));
        double durationSum = 0;
        long durationCount = 0;
        for (ReviewRecord record : records) {
            News news = newsMap.get(record.getNewsId());
            if (news != null && news.getSubmitTime() != null && record.getCreateTime() != null
                    && record.getCreateTime().isAfter(news.getSubmitTime())) {
                durationSum += Duration.between(news.getSubmitTime(), record.getCreateTime()).toMinutes() / 60.0;
                durationCount++;
            }
        }
        vo.setAverageReviewHours(durationCount > 0
                ? Math.round(durationSum * 10.0 / durationCount) / 10.0 : 0.0);

        Map<Long, Long> categoryCounts = new java.util.HashMap<>();
        for (ReviewRecord record : records) {
            News news = newsMap.get(record.getNewsId());
            if (news != null && news.getCategoryId() != null) {
                categoryCounts.merge(news.getCategoryId(), 1L, Long::sum);
            }
        }
        List<StatCountVO> categoryDistribution = new ArrayList<>();
        for (NewsCategory category : newsCategoryMapper.selectList(
                new LambdaQueryWrapper<NewsCategory>().orderByAsc(NewsCategory::getSortOrder).orderByAsc(NewsCategory::getId))) {
            long count = categoryCounts.getOrDefault(category.getId(), 0L);
            if (count > 0) {
                categoryDistribution.add(new StatCountVO(category.getCategoryName(), count));
            }
        }
        vo.setCategoryDistribution(categoryDistribution);
        vo.setRecheckCount((long) recheckList(reviewerId).size());
        vo.setTrend(buildReviewTrend(reviewerId, 7));
        vo.setTrend30(buildReviewTrend(reviewerId, 30));
        return vo;
    }

    public List<NewsVO> recheckList(Long reviewerId) {
        List<ReviewRecord> rejects = reviewRecordMapper.selectList(
                new LambdaQueryWrapper<ReviewRecord>()
                        .eq(ReviewRecord::getReviewerId, reviewerId)
                        .eq(ReviewRecord::getAction, "reject")
        );
        if (rejects.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> newsIds = rejects.stream().map(ReviewRecord::getNewsId).distinct().toList();
        List<News> pending = newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .in(News::getId, newsIds)
                        .eq(News::getStatus, "pending")
                        .orderByDesc(News::getUpdateTime)
                        .orderByDesc(News::getId)
        );
        return pending.stream().map(newsService::toVO).toList();
    }

    private List<NewsTrendVO> buildReviewTrend(Long reviewerId, int days) {
        ZoneId zone = ZoneId.of("Asia/Shanghai");
        LocalDate today = LocalDate.now(zone);
        LocalDate start = today.minusDays(days - 1L);
        LocalDateTime startTime = start.atStartOfDay();
        LocalDateTime endExclusive = today.plusDays(1).atStartOfDay();
        List<ReviewRecord> records = reviewRecordMapper.selectList(
                new LambdaQueryWrapper<ReviewRecord>()
                        .eq(ReviewRecord::getReviewerId, reviewerId)
                        .ge(ReviewRecord::getCreateTime, startTime)
                        .lt(ReviewRecord::getCreateTime, endExclusive)
        );
        Map<LocalDate, Long> dayCount = records.stream()
                .map(ReviewRecord::getCreateTime)
                .filter(time -> time != null)
                .collect(Collectors.groupingBy(LocalDateTime::toLocalDate, Collectors.counting()));
        List<NewsTrendVO> trend = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            LocalDate day = start.plusDays(i);
            trend.add(new NewsTrendVO(day.toString(), dayCount.getOrDefault(day, 0L)));
        }
        return trend;
    }

    private Long countMyAction(Long reviewerId, String action) {
        return reviewRecordMapper.selectCount(
                new LambdaQueryWrapper<ReviewRecord>()
                        .eq(ReviewRecord::getReviewerId, reviewerId)
                        .eq(ReviewRecord::getAction, action)
        );
    }

    public List<ReviewRecordVO> myRecords(Long reviewerId) {
        List<ReviewRecord> records = reviewRecordMapper.selectList(
                new LambdaQueryWrapper<ReviewRecord>()
                        .eq(ReviewRecord::getReviewerId, reviewerId)
                        .in(ReviewRecord::getAction, List.of("approve", "reject", "offline"))
                        .orderByDesc(ReviewRecord::getCreateTime)
                        .orderByDesc(ReviewRecord::getId)
        );
        if (records.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> newsIds = records.stream().map(ReviewRecord::getNewsId).distinct().toList();
        Map<Long, News> newsMap = newsMapper.selectBatchIds(newsIds).stream()
                .collect(Collectors.toMap(News::getId, Function.identity()));
        SysUser reviewer = sysUserMapper.selectById(reviewerId);
        String reviewerName = reviewer != null
                ? (reviewer.getRealName() != null ? reviewer.getRealName() : reviewer.getUsername())
                : null;
        return records.stream().map(record -> {
            ReviewRecordVO vo = new ReviewRecordVO();
            vo.setId(record.getId());
            vo.setNewsId(record.getNewsId());
            News news = newsMap.get(record.getNewsId());
            vo.setNewsTitle(news != null ? news.getTitle() : null);
            vo.setCategoryName(news != null ? categoryName(news.getCategoryId()) : null);
            vo.setReviewerId(record.getReviewerId());
            vo.setReviewerName(reviewerName);
            vo.setAction(record.getAction());
            vo.setComment(record.getComment());
            vo.setCreateTime(record.getCreateTime());
            return vo;
        }).toList();
    }

    public List<ReviewRecordVO> records(Long newsId, Long currentUserId, String roleCode) {
        News news = newsMapper.selectById(newsId);
        if (news == null) {
            throw new BizException(404, "新闻不存在");
        }
        if ("EDITOR".equals(roleCode)) {
            if (currentUserId == null || !currentUserId.equals(news.getCreateBy())) {
                throw new BizException(403, "只能查看自己稿件的审核记录");
            }
        } else if (!"REVIEWER".equals(roleCode)) {
            throw new BizException(403, "无权限查看审核记录");
        }

        List<ReviewRecord> records = reviewRecordMapper.selectList(
                new LambdaQueryWrapper<ReviewRecord>()
                        .eq(ReviewRecord::getNewsId, newsId)
                        .orderByAsc(ReviewRecord::getCreateTime)
                        .orderByAsc(ReviewRecord::getId)
        );
        if (records.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> userIds = records.stream()
                .map(ReviewRecord::getReviewerId)
                .distinct()
                .toList();

        Map<Long, SysUser> userMap = sysUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));

        return records.stream().map(record -> {
            ReviewRecordVO vo = new ReviewRecordVO();
            vo.setId(record.getId());
            vo.setNewsId(record.getNewsId());
            vo.setNewsTitle(news.getTitle());
            vo.setCategoryName(categoryName(news.getCategoryId()));
            vo.setReviewerId(record.getReviewerId());
            SysUser user = userMap.get(record.getReviewerId());
            vo.setReviewerName(user != null ? (user.getRealName() != null ? user.getRealName() : user.getUsername()) : null);
            vo.setAction(record.getAction());
            vo.setComment(record.getComment());
            vo.setCreateTime(record.getCreateTime());
            return vo;
        }).toList();
    }

    public PageResult<ReviewRecordVO> myRecordsPage(Long reviewerId, String action,
                                                    LocalDate startDate, LocalDate endDate,
                                                    long pageNum, long pageSize) {
        long safePageNum = pageNum < 1 ? 1 : pageNum;
        long safePageSize = pageSize < 1 ? 10 : Math.min(pageSize, 100);
        LambdaQueryWrapper<ReviewRecord> wrapper = new LambdaQueryWrapper<ReviewRecord>()
                .eq(ReviewRecord::getReviewerId, reviewerId)
                .in(ReviewRecord::getAction, List.of("approve", "reject", "offline"));
        if (StringUtils.hasText(action)) {
            wrapper.eq(ReviewRecord::getAction, action.trim());
        }
        if (startDate != null) {
            wrapper.ge(ReviewRecord::getCreateTime, startDate.atStartOfDay());
        }
        if (endDate != null) {
            wrapper.lt(ReviewRecord::getCreateTime, endDate.plusDays(1).atStartOfDay());
        }
        wrapper.orderByDesc(ReviewRecord::getCreateTime).orderByDesc(ReviewRecord::getId);
        Page<ReviewRecord> page = reviewRecordMapper.selectPage(new Page<>(safePageNum, safePageSize), wrapper);
        List<Long> newsIds = page.getRecords().stream().map(ReviewRecord::getNewsId).distinct().toList();
        Map<Long, News> newsMap = newsIds.isEmpty() ? Collections.emptyMap()
                : newsMapper.selectBatchIds(newsIds).stream().collect(Collectors.toMap(News::getId, Function.identity()));
        SysUser reviewer = sysUserMapper.selectById(reviewerId);
        String reviewerName = reviewer != null
                ? (reviewer.getRealName() != null ? reviewer.getRealName() : reviewer.getUsername())
                : null;
        List<ReviewRecordVO> records = page.getRecords().stream().map(record -> {
            ReviewRecordVO vo = new ReviewRecordVO();
            vo.setId(record.getId());
            vo.setNewsId(record.getNewsId());
            News news = newsMap.get(record.getNewsId());
            vo.setNewsTitle(news != null ? news.getTitle() : null);
            vo.setCategoryName(news != null ? categoryName(news.getCategoryId()) : null);
            vo.setReviewerId(record.getReviewerId());
            vo.setReviewerName(reviewerName);
            vo.setAction(record.getAction());
            vo.setComment(record.getComment());
            vo.setCreateTime(record.getCreateTime());
            return vo;
        }).toList();
        return new PageResult<>(records, page.getTotal(), safePageNum, safePageSize);
    }

    private String categoryName(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        NewsCategory category = newsCategoryMapper.selectById(categoryId);
        return category != null ? category.getCategoryName() : null;
    }

    private void saveRecord(Long newsId, Long reviewerId, String action, String comment) {
        ReviewRecord record = new ReviewRecord();
        record.setNewsId(newsId);
        record.setReviewerId(reviewerId);
        record.setAction(action);
        record.setComment(comment);
        reviewRecordMapper.insert(record);
    }
}

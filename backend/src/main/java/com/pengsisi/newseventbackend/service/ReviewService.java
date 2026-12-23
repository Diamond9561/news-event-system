package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.NewsVO;
import com.pengsisi.newseventbackend.dto.ReviewRecordVO;
import com.pengsisi.newseventbackend.dto.ReviewStatsVO;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.ReviewRecord;
import com.pengsisi.newseventbackend.entity.SysUser;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.ReviewRecordMapper;
import com.pengsisi.newseventbackend.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final NewsMapper newsMapper;
    private final ReviewRecordMapper reviewRecordMapper;
    private final SysUserMapper sysUserMapper;
    private final NewsService newsService;
    private final OperationLogService operationLogService;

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

        saveRecord(newsId, reviewerId, "approve", "审核通过");
        operationLogService.log(reviewerId, "REVIEW_APPROVE", "NEWS", newsId, news.getTitle(), "审核通过");
        operationLogService.log(reviewerId, "NEWS_PUBLISH", "NEWS", newsId, news.getTitle(), "新闻发布");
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
    }

    public ReviewStatsVO stats(Long reviewerId) {
        ReviewStatsVO vo = new ReviewStatsVO();
        vo.setPendingCount(newsMapper.selectCount(
                new LambdaQueryWrapper<News>().eq(News::getStatus, "pending")
        ));
        vo.setPublishedCount(newsMapper.selectCount(
                new LambdaQueryWrapper<News>().eq(News::getStatus, "published")
        ));
        vo.setMyApproveCount(countMyAction(reviewerId, "approve"));
        vo.setMyRejectCount(countMyAction(reviewerId, "reject"));
        vo.setMyOfflineCount(countMyAction(reviewerId, "offline"));
        vo.setMyTotalCount(vo.getMyApproveCount() + vo.getMyRejectCount() + vo.getMyOfflineCount());
        return vo;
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
                        .orderByDesc(ReviewRecord::getCreateTime)
                        .orderByDesc(ReviewRecord::getId)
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
            vo.setReviewerId(record.getReviewerId());
            SysUser user = userMap.get(record.getReviewerId());
            vo.setReviewerName(user != null ? (user.getRealName() != null ? user.getRealName() : user.getUsername()) : null);
            vo.setAction(record.getAction());
            vo.setComment(record.getComment());
            vo.setCreateTime(record.getCreateTime());
            return vo;
        }).toList();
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
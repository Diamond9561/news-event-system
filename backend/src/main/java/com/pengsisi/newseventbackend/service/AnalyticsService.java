package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.dto.AnalyticsVO;
import com.pengsisi.newseventbackend.dto.NewsTrendVO;
import com.pengsisi.newseventbackend.dto.StatCountVO;
import com.pengsisi.newseventbackend.entity.Event;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsCategory;
import com.pengsisi.newseventbackend.entity.NewsSource;
import com.pengsisi.newseventbackend.entity.ReviewRecord;
import com.pengsisi.newseventbackend.mapper.EventMapper;
import com.pengsisi.newseventbackend.mapper.NewsCategoryMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.NewsSourceMapper;
import com.pengsisi.newseventbackend.mapper.ReviewRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private static final ZoneId SHANGHAI_ZONE = ZoneId.of("Asia/Shanghai");

    private final NewsMapper newsMapper;
    private final EventMapper eventMapper;
    private final NewsSourceMapper newsSourceMapper;
    private final NewsCategoryMapper newsCategoryMapper;
    private final ReviewRecordMapper reviewRecordMapper;
    private final TagService tagService;

    public AnalyticsVO overview() {
        AnalyticsVO vo = new AnalyticsVO();
        vo.setNewsTotal(newsMapper.selectCount(null));
        vo.setEventTotal(eventMapper.selectCount(null));
        vo.setPendingCount(newsMapper.selectCount(
                new LambdaQueryWrapper<News>().eq(News::getStatus, "pending")
        ));

        List<News> regions = newsMapper.selectList(
                new LambdaQueryWrapper<News>().select(News::getRegion)
        );
        Map<String, Long> regionCount = regions.stream()
                .collect(Collectors.groupingBy(
                        news -> StringUtils.hasText(news.getRegion()) ? news.getRegion() : "未分类",
                        Collectors.counting()
                ));
        vo.setRegionStats(toStatList(regionCount));

        List<News> categoryNews = newsMapper.selectList(
                new LambdaQueryWrapper<News>().select(News::getCategoryId)
        );
        Map<Long, Long> categoryCount = categoryNews.stream()
                .filter(news -> news.getCategoryId() != null)
                .collect(Collectors.groupingBy(News::getCategoryId, Collectors.counting()));
        Map<Long, NewsCategory> categoryMap = categoryCount.isEmpty()
                ? Map.of()
                : newsCategoryMapper.selectBatchIds(categoryCount.keySet()).stream()
                        .collect(Collectors.toMap(NewsCategory::getId, category -> category));
        List<StatCountVO> categoryStats = categoryCount.entrySet().stream()
                .map(entry -> {
                    NewsCategory category = categoryMap.get(entry.getKey());
                    String name = category != null ? category.getCategoryName() : "未分类";
                    return new StatCountVO(name, entry.getValue());
                })
                .sorted(Comparator.comparing(StatCountVO::getCount).reversed()
                        .thenComparing(StatCountVO::getName))
                .toList();
        vo.setCategoryStats(categoryStats);

        List<Event> eventTypes = eventMapper.selectList(
                new LambdaQueryWrapper<Event>().select(Event::getEventType)
        );
        Map<String, Long> eventTypeCount = eventTypes.stream()
                .collect(Collectors.groupingBy(
                        event -> StringUtils.hasText(event.getEventType()) ? event.getEventType() : "未分类",
                        Collectors.counting()
                ));
        vo.setEventTypeStats(toStatList(eventTypeCount));

        vo.setPublishTrend(buildPublishTrend());

        List<NewsSource> sources = newsSourceMapper.selectList(
                new LambdaQueryWrapper<NewsSource>().select(NewsSource::getTrustLevel)
        );
        Map<String, Long> trustCount = sources.stream()
                .collect(Collectors.groupingBy(
                        source -> StringUtils.hasText(source.getTrustLevel()) ? source.getTrustLevel() : "未分类",
                        Collectors.counting()
                ));
        vo.setSourceTrustStats(toStatList(trustCount));

        List<Event> focusEvents = eventMapper.selectList(
                new LambdaQueryWrapper<Event>().select(Event::getFocusLevel)
        );
        Map<String, Long> focusCount = focusEvents.stream()
                .collect(Collectors.groupingBy(
                        event -> StringUtils.hasText(event.getFocusLevel()) ? event.getFocusLevel() : "未分类",
                        Collectors.counting()
                ));
        vo.setEventFocusStats(toStatList(focusCount));

        Long approveCount = reviewRecordMapper.selectCount(
                new LambdaQueryWrapper<ReviewRecord>().eq(ReviewRecord::getAction, "approve")
        );
        Long rejectCount = reviewRecordMapper.selectCount(
                new LambdaQueryWrapper<ReviewRecord>().eq(ReviewRecord::getAction, "reject")
        );
        vo.setReviewApproveCount(approveCount);
        vo.setReviewRejectCount(rejectCount);
        long reviewedCount = approveCount + rejectCount;
        double approvalRate = reviewedCount > 0
                ? Math.round(approveCount * 1000.0 / reviewedCount) / 10.0
                : 0.0;
        vo.setReviewApprovalRate(approvalRate);
        vo.setTagHeatTop(tagService.hotTags(10));
        return vo;
    }

    private List<StatCountVO> toStatList(Map<String, Long> countMap) {
        return countMap.entrySet().stream()
                .map(entry -> new StatCountVO(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(StatCountVO::getCount).reversed()
                        .thenComparing(StatCountVO::getName))
                .toList();
    }

    private List<NewsTrendVO> buildPublishTrend() {
        LocalDate today = LocalDate.now(SHANGHAI_ZONE);
        LocalDate startDate = today.minusDays(6);
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime endExclusive = today.plusDays(1).atStartOfDay();

        List<News> publishedNews = newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .select(News::getPublishTime)
                        .in(News::getStatus, "published", "offline")
                        .ge(News::getPublishTime, start)
                        .lt(News::getPublishTime, endExclusive)
        );

        Map<LocalDate, Long> dayCount = publishedNews.stream()
                .filter(news -> news.getPublishTime() != null)
                .collect(Collectors.groupingBy(
                        news -> news.getPublishTime().toLocalDate(),
                        Collectors.counting()
                ));

        List<NewsTrendVO> trend = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate day = startDate.plusDays(i);
            trend.add(new NewsTrendVO(day.toString(), dayCount.getOrDefault(day, 0L)));
        }
        return trend;
    }
}

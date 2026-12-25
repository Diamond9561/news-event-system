package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.EventBriefVO;
import com.pengsisi.newseventbackend.dto.EventDetailVO;
import com.pengsisi.newseventbackend.dto.EventSaveRequest;
import com.pengsisi.newseventbackend.dto.NewsVO;
import com.pengsisi.newseventbackend.dto.SourceStatVO;
import com.pengsisi.newseventbackend.entity.Event;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsSource;
import com.pengsisi.newseventbackend.mapper.EventMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.NewsSourceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventMapper eventMapper;
    private final NewsMapper newsMapper;
    private final NewsSourceMapper newsSourceMapper;
    private final NewsService newsService;
    private final ViewHistoryService viewHistoryService;
    private final EventTimelineService eventTimelineService;
    private final EventParticipantService eventParticipantService;

    public List<Event> list(String keyword, String region, String status, String eventType, String focusLevel) {
        LambdaQueryWrapper<Event> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Event::getEventName, keyword.trim());
        }
        if (StringUtils.hasText(region)) {
            wrapper.eq(Event::getRegion, region.trim());
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(Event::getStatus, status);
        }
        if (StringUtils.hasText(eventType)) {
            wrapper.eq(Event::getEventType, eventType.trim());
        }
        if (StringUtils.hasText(focusLevel)) {
            wrapper.eq(Event::getFocusLevel, focusLevel);
        }
        wrapper.last("ORDER BY (region = '中国') DESC, start_time DESC, id DESC");
        return eventMapper.selectList(wrapper);
    }

    public EventDetailVO detail(Long id, Long currentUserId) {
        Event event = eventMapper.selectById(id);
        if (event == null) {
            throw new BizException(404, "事件不存在");
        }
        viewHistoryService.record(currentUserId, "EVENT", id);

        List<News> publishedNews = newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .eq(News::getEventId, id)
                        .eq(News::getStatus, "published")
                        .orderByAsc(News::getPublishTime)
        );

        List<NewsVO> newsVOS = publishedNews.stream()
                .map(newsService::toVO)
                .toList();

        EventDetailVO vo = new EventDetailVO();
        vo.setId(event.getId());
        vo.setEventName(event.getEventName());
        vo.setEventType(event.getEventType());
        vo.setRegion(event.getRegion());
        vo.setDescription(event.getDescription());
        vo.setLatestProgress(event.getLatestProgress());
        vo.setCoverImage(event.getCoverImage());
        vo.setImageCaption(event.getImageCaption());
        vo.setImageCredit(event.getImageCredit());
        vo.setStartTime(event.getStartTime());
        vo.setEndTime(event.getEndTime());
        vo.setFocusLevel(event.getFocusLevel());
        vo.setStatus(event.getStatus());
        vo.setNewsList(newsVOS);
        vo.setPublishedNewsCount((long) publishedNews.size());

        Map<Long, Long> sourceCountMap = publishedNews.stream()
                .filter(news -> news.getSourceId() != null)
                .collect(Collectors.groupingBy(News::getSourceId, Collectors.counting()));
        List<SourceStatVO> sourceStats = new ArrayList<>();
        if (!sourceCountMap.isEmpty()) {
            Map<Long, NewsSource> sourceMap = newsSourceMapper.selectBatchIds(sourceCountMap.keySet()).stream()
                    .collect(Collectors.toMap(NewsSource::getId, Function.identity()));
            sourceStats = sourceCountMap.entrySet().stream()
                    .map(entry -> {
                        NewsSource source = sourceMap.get(entry.getKey());
                        String sourceName = source != null ? source.getSourceName() : "未知信源";
                        return new SourceStatVO(entry.getKey(), sourceName, entry.getValue());
                    })
                    .sorted(Comparator.comparing(SourceStatVO::getCount).reversed()
                            .thenComparing(SourceStatVO::getSourceName))
                    .toList();
        }
        vo.setSourceStats(sourceStats);
        vo.setSourceCount((long) sourceStats.size());

        LocalDateTime latestUpdateTime = event.getUpdateTime();
        for (News news : publishedNews) {
            if (news.getUpdateTime() != null
                    && (latestUpdateTime == null || news.getUpdateTime().isAfter(latestUpdateTime))) {
                latestUpdateTime = news.getUpdateTime();
            }
        }
        vo.setLatestUpdateTime(latestUpdateTime);

        if (event.getStartTime() != null) {
            LocalDate endDate = event.getEndTime() != null
                    ? event.getEndTime().toLocalDate()
                    : LocalDate.now(ZoneId.of("Asia/Shanghai"));
            long days = ChronoUnit.DAYS.between(event.getStartTime().toLocalDate(), endDate) + 1;
            vo.setDurationDays(Math.max(days, 0L));
        } else {
            vo.setDurationDays(null);
        }

        vo.setRelatedEvents(buildRelatedEvents(event));
        vo.setTimeline(eventTimelineService.listByEvent(id));
        vo.setParticipants(eventParticipantService.listByEvent(id));
        return vo;
    }

    private List<EventBriefVO> buildRelatedEvents(Event event) {
        List<Event> related = new ArrayList<>();
        boolean hasRegion = StringUtils.hasText(event.getRegion());
        boolean hasType = StringUtils.hasText(event.getEventType());

        if (hasRegion || hasType) {
            LambdaQueryWrapper<Event> wrapper = new LambdaQueryWrapper<>();
            wrapper.ne(Event::getId, event.getId());
            if (hasRegion && hasType) {
                wrapper.and(w -> w.eq(Event::getRegion, event.getRegion())
                        .or().eq(Event::getEventType, event.getEventType()));
            } else if (hasRegion) {
                wrapper.eq(Event::getRegion, event.getRegion());
            } else {
                wrapper.eq(Event::getEventType, event.getEventType());
            }
            wrapper.orderByDesc(Event::getStartTime).orderByDesc(Event::getId).last("LIMIT 3");
            related.addAll(eventMapper.selectList(wrapper));
        }

        if (related.size() < 3) {
            List<Long> excludedIds = new ArrayList<>();
            excludedIds.add(event.getId());
            related.forEach(item -> excludedIds.add(item.getId()));
            LambdaQueryWrapper<Event> fillWrapper = new LambdaQueryWrapper<>();
            fillWrapper.notIn(Event::getId, excludedIds)
                    .orderByDesc(Event::getStartTime)
                    .orderByDesc(Event::getId)
                    .last("LIMIT " + (3 - related.size()));
            related.addAll(eventMapper.selectList(fillWrapper));
        }

        return related.stream().map(this::toBrief).toList();
    }

    public EventBriefVO toBrief(Event event) {
        EventBriefVO vo = new EventBriefVO();
        vo.setId(event.getId());
        vo.setEventName(event.getEventName());
        vo.setEventType(event.getEventType());
        vo.setRegion(event.getRegion());
        vo.setStartTime(event.getStartTime());
        vo.setFocusLevel(event.getFocusLevel());
        vo.setStatus(event.getStatus());
        vo.setLatestProgress(event.getLatestProgress());
        vo.setCoverImage(event.getCoverImage());
        return vo;
    }

    public Long create(EventSaveRequest req) {
        Event event = new Event();
        event.setEventName(req.getEventName().trim());
        event.setEventType(req.getEventType());
        event.setRegion(req.getRegion());
        event.setDescription(req.getDescription());
        event.setLatestProgress(req.getLatestProgress());
        event.setCoverImage(req.getCoverImage());
        event.setImageCaption(req.getImageCaption());
        event.setImageCredit(req.getImageCredit());
        event.setStartTime(req.getStartTime());
        event.setEndTime(req.getEndTime());
        event.setFocusLevel(req.getFocusLevel() != null ? req.getFocusLevel() : "normal");
        event.setStatus(req.getStatus() != null ? req.getStatus() : "tracking");
        eventMapper.insert(event);
        return event.getId();
    }

    public void update(Long id, EventSaveRequest req) {
        Event event = eventMapper.selectById(id);
        if (event == null) {
            throw new BizException(404, "事件不存在");
        }
        event.setEventName(req.getEventName().trim());
        event.setEventType(req.getEventType());
        event.setRegion(req.getRegion());
        event.setDescription(req.getDescription());
        event.setLatestProgress(req.getLatestProgress());
        event.setCoverImage(req.getCoverImage());
        event.setImageCaption(req.getImageCaption());
        event.setImageCredit(req.getImageCredit());
        event.setStartTime(req.getStartTime());
        event.setEndTime(req.getEndTime());
        event.setFocusLevel(req.getFocusLevel() != null ? req.getFocusLevel() : "normal");
        event.setStatus(req.getStatus() != null ? req.getStatus() : "tracking");
        eventMapper.updateById(event);
    }

    public void delete(Long id) {
        Event event = eventMapper.selectById(id);
        if (event == null) {
            throw new BizException(404, "事件不存在");
        }
        Long newsCount = newsMapper.selectCount(
                new LambdaQueryWrapper<News>().eq(News::getEventId, id)
        );
        if (newsCount > 0) {
            throw new BizException(409, "该事件下存在关联新闻，无法删除");
        }
        eventMapper.deleteById(id);
    }
}

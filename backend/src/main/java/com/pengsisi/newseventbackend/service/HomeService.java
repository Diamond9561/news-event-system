package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.dto.HomeOverviewVO;
import com.pengsisi.newseventbackend.entity.Event;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.mapper.EventMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.NewsSourceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class HomeService {

    private static final ZoneId SHANGHAI_ZONE = ZoneId.of("Asia/Shanghai");

    private final NewsMapper newsMapper;
    private final EventMapper eventMapper;
    private final NewsSourceMapper newsSourceMapper;
    private final EventService eventService;
    private final TagService tagService;

    public HomeOverviewVO overview() {
        HomeOverviewVO vo = new HomeOverviewVO();
        vo.setPublishedNewsTotal(newsMapper.selectCount(
                new LambdaQueryWrapper<News>().eq(News::getStatus, "published")
        ));
        vo.setTrackingEventCount(eventMapper.selectCount(
                new LambdaQueryWrapper<Event>().eq(Event::getStatus, "tracking")
        ));
        vo.setSourceCount(newsSourceMapper.selectCount(null));

        LocalDate today = LocalDate.now(SHANGHAI_ZONE);
        LocalDateTime start = today.minusDays(6).atStartOfDay();
        LocalDateTime endExclusive = today.plusDays(1).atStartOfDay();
        vo.setRecent7DaysCount(newsMapper.selectCount(
                new LambdaQueryWrapper<News>()
                        .eq(News::getStatus, "published")
                        .ge(News::getPublishTime, start)
                        .lt(News::getPublishTime, endExclusive)
        ));

        List<Event> highFocusEvents = eventMapper.selectList(
                new LambdaQueryWrapper<Event>()
                        .eq(Event::getFocusLevel, "high")
                        .orderByDesc(Event::getStartTime)
                        .orderByDesc(Event::getId)
                        .last("LIMIT 6")
        );
        vo.setHighFocusEvents(highFocusEvents.stream().map(eventService::toBrief).toList());
        vo.setHotTags(tagService.hotTags(12));
        return vo;
    }
}

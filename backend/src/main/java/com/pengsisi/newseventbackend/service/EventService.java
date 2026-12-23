package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.EventDetailVO;
import com.pengsisi.newseventbackend.dto.EventSaveRequest;
import com.pengsisi.newseventbackend.dto.NewsVO;
import com.pengsisi.newseventbackend.entity.Event;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.mapper.EventMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventMapper eventMapper;
    private final NewsMapper newsMapper;
    private final NewsService newsService;

    public List<Event> list(String keyword, String region, String status) {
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
        wrapper.orderByDesc(Event::getStartTime).orderByDesc(Event::getId);
        return eventMapper.selectList(wrapper);
    }

    public EventDetailVO detail(Long id) {
        Event event = eventMapper.selectById(id);
        if (event == null) {
            throw new BizException(404, "事件不存在");
        }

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
        vo.setStartTime(event.getStartTime());
        vo.setEndTime(event.getEndTime());
        vo.setFocusLevel(event.getFocusLevel());
        vo.setStatus(event.getStatus());
        vo.setNewsList(newsVOS);
        return vo;
    }

    public Long create(EventSaveRequest req) {
        Event event = new Event();
        event.setEventName(req.getEventName().trim());
        event.setEventType(req.getEventType());
        event.setRegion(req.getRegion());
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

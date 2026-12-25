package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.EventTimelineVO;
import com.pengsisi.newseventbackend.entity.EventTimeline;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.mapper.EventMapper;
import com.pengsisi.newseventbackend.mapper.EventTimelineMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EventTimelineService {
    private final EventTimelineMapper timelineMapper;
    private final EventMapper eventMapper;
    private final NewsMapper newsMapper;

    public List<EventTimelineVO> listByEvent(Long eventId) {
        List<EventTimeline> list = timelineMapper.selectList(
                new LambdaQueryWrapper<EventTimeline>()
                        .eq(EventTimeline::getEventId, eventId)
                        .orderByAsc(EventTimeline::getEventTime)
                        .orderByAsc(EventTimeline::getSortOrder)
                        .orderByAsc(EventTimeline::getId)
        );
        if (list.isEmpty()) return List.of();
        List<Long> newsIds = list.stream().map(EventTimeline::getRelatedNewsId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        Map<Long, News> newsMap = newsIds.isEmpty() ? Map.of()
                : newsMapper.selectBatchIds(newsIds).stream().collect(Collectors.toMap(News::getId, Function.identity()));
        return list.stream().map(item -> {
            EventTimelineVO vo = new EventTimelineVO();
            vo.setId(item.getId());
            vo.setEventId(item.getEventId());
            vo.setTitle(item.getTitle());
            vo.setDescription(item.getDescription());
            vo.setEventTime(item.getEventTime());
            vo.setNodeType(item.getNodeType());
            vo.setRelatedNewsId(item.getRelatedNewsId());
            vo.setSortOrder(item.getSortOrder());
            News news = newsMap.get(item.getRelatedNewsId());
            if (news != null) vo.setRelatedNewsTitle(news.getTitle());
            return vo;
        }).toList();
    }

    public EventTimeline save(EventTimeline item) {
        if (item.getEventId() == null || eventMapper.selectById(item.getEventId()) == null) {
            throw new BizException(400, "事件不存在");
        }
        if (item.getId() == null) timelineMapper.insert(item);
        else timelineMapper.updateById(item);
        return item;
    }

    public void delete(Long id) {
        timelineMapper.deleteById(id);
    }
}

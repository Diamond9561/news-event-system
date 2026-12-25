package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.entity.Event;
import com.pengsisi.newseventbackend.entity.UserFavoriteEvent;
import com.pengsisi.newseventbackend.mapper.EventMapper;
import com.pengsisi.newseventbackend.mapper.UserFavoriteEventMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final UserFavoriteEventMapper userFavoriteEventMapper;
    private final EventMapper eventMapper;
    private final PointsService pointsService;

    @Transactional(rollbackFor = Exception.class)
    public void add(Long userId, Long eventId) {
        if (eventId == null) {
            throw new BizException(400, "事件ID不能为空");
        }
        Event event = eventMapper.selectById(eventId);
        if (event == null) {
            throw new BizException(404, "事件不存在");
        }

        Long count = userFavoriteEventMapper.selectCount(
                new LambdaQueryWrapper<UserFavoriteEvent>()
                        .eq(UserFavoriteEvent::getUserId, userId)
                        .eq(UserFavoriteEvent::getEventId, eventId)
        );
        if (count > 0) {
            // 幂等：已收藏直接返回成功
            return;
        }

        UserFavoriteEvent favorite = new UserFavoriteEvent();
        favorite.setUserId(userId);
        favorite.setEventId(eventId);
        userFavoriteEventMapper.insert(favorite);
        pointsService.awardOnce(userId, 2, "FAVORITE", "收藏事件", "EVENT", eventId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void remove(Long userId, Long eventId) {
        userFavoriteEventMapper.delete(
                new LambdaQueryWrapper<UserFavoriteEvent>()
                        .eq(UserFavoriteEvent::getUserId, userId)
                        .eq(UserFavoriteEvent::getEventId, eventId)
        );
    }

    public List<Event> myFavorites(Long userId) {
        List<UserFavoriteEvent> favorites = userFavoriteEventMapper.selectList(
                new LambdaQueryWrapper<UserFavoriteEvent>()
                        .eq(UserFavoriteEvent::getUserId, userId)
                        .orderByDesc(UserFavoriteEvent::getCreateTime)
                        .orderByDesc(UserFavoriteEvent::getId)
        );
        if (favorites.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> eventIds = favorites.stream()
                .map(UserFavoriteEvent::getEventId)
                .toList();

        List<Event> events = eventMapper.selectBatchIds(eventIds);
        Map<Long, Event> eventMap = events.stream()
                .collect(Collectors.toMap(Event::getId, Function.identity()));

        return favorites.stream()
                .map(f -> eventMap.get(f.getEventId()))
                .filter(e -> e != null)
                .toList();
    }

    public boolean isFavorite(Long userId, Long eventId) {
        Long count = userFavoriteEventMapper.selectCount(
                new LambdaQueryWrapper<UserFavoriteEvent>()
                        .eq(UserFavoriteEvent::getUserId, userId)
                        .eq(UserFavoriteEvent::getEventId, eventId)
        );
        return count > 0;
    }
}

package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.dto.ViewHistoryVO;
import com.pengsisi.newseventbackend.entity.Event;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsCategory;
import com.pengsisi.newseventbackend.entity.NewsSource;
import com.pengsisi.newseventbackend.entity.UserViewHistory;
import com.pengsisi.newseventbackend.mapper.EventMapper;
import com.pengsisi.newseventbackend.mapper.NewsCategoryMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.NewsSourceMapper;
import com.pengsisi.newseventbackend.mapper.UserViewHistoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ViewHistoryService {

    private static final int MAX_ITEMS = 50;

    private final UserViewHistoryMapper userViewHistoryMapper;
    private final NewsMapper newsMapper;
    private final EventMapper eventMapper;
    private final NewsCategoryMapper newsCategoryMapper;
    private final NewsSourceMapper newsSourceMapper;

    @Transactional(rollbackFor = Exception.class)
    public void record(Long userId, String targetType, Long targetId) {
        if (userId == null || targetId == null || !StringUtils.hasText(targetType)) {
            return;
        }
        String type = targetType.trim().toUpperCase();
        if (!"NEWS".equals(type) && !"EVENT".equals(type)) {
            return;
        }
        if (!targetExists(type, targetId)) {
            return;
        }
        UserViewHistory exist = userViewHistoryMapper.selectOne(
                new LambdaQueryWrapper<UserViewHistory>()
                        .eq(UserViewHistory::getUserId, userId)
                        .eq(UserViewHistory::getTargetType, type)
                        .eq(UserViewHistory::getTargetId, targetId)
        );
        if (exist == null) {
            UserViewHistory history = new UserViewHistory();
            history.setUserId(userId);
            history.setTargetType(type);
            history.setTargetId(targetId);
            history.setViewTime(LocalDateTime.now());
            userViewHistoryMapper.insert(history);
        } else {
            exist.setViewTime(LocalDateTime.now());
            userViewHistoryMapper.updateById(exist);
        }
    }

    public List<ViewHistoryVO> list(Long userId) {
        if (userId == null) {
            return List.of();
        }
        List<UserViewHistory> histories = userViewHistoryMapper.selectList(
                new LambdaQueryWrapper<UserViewHistory>()
                        .eq(UserViewHistory::getUserId, userId)
                        .orderByDesc(UserViewHistory::getViewTime)
                        .orderByDesc(UserViewHistory::getId)
                        .last("LIMIT " + MAX_ITEMS)
        );
        List<ViewHistoryVO> result = new ArrayList<>();
        for (UserViewHistory history : histories) {
            ViewHistoryVO vo = toVO(history);
            if (vo != null) {
                result.add(vo);
            }
        }
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public void clear(Long userId) {
        if (userId == null) {
            return;
        }
        userViewHistoryMapper.delete(
                new LambdaQueryWrapper<UserViewHistory>().eq(UserViewHistory::getUserId, userId)
        );
    }

    private boolean targetExists(String type, Long targetId) {
        if ("NEWS".equals(type)) {
            return newsMapper.selectById(targetId) != null;
        }
        return eventMapper.selectById(targetId) != null;
    }

    private ViewHistoryVO toVO(UserViewHistory history) {
        ViewHistoryVO vo = new ViewHistoryVO();
        vo.setTargetType(history.getTargetType());
        vo.setTargetId(history.getTargetId());
        vo.setViewTime(history.getViewTime());
        if ("NEWS".equals(history.getTargetType())) {
            News news = newsMapper.selectById(history.getTargetId());
            if (news == null) {
                return null;
            }
            vo.setTitle(news.getTitle());
            vo.setSummary(news.getSummary());
            vo.setCoverImage(news.getCoverImage());
            vo.setRoute("/news/" + news.getId());
            List<String> parts = new ArrayList<>();
            if (news.getCategoryId() != null) {
                NewsCategory category = newsCategoryMapper.selectById(news.getCategoryId());
                if (category != null) {
                    parts.add(category.getCategoryName());
                }
            }
            if (news.getSourceId() != null) {
                NewsSource source = newsSourceMapper.selectById(news.getSourceId());
                if (source != null) {
                    parts.add(source.getSourceName());
                }
            }
            vo.setSubtitle(String.join(" · ", parts));
            return vo;
        }
        Event event = eventMapper.selectById(history.getTargetId());
        if (event == null) {
            return null;
        }
        vo.setTitle(event.getEventName());
        vo.setSummary(event.getLatestProgress() != null ? event.getLatestProgress() : event.getDescription());
        vo.setCoverImage(event.getCoverImage());
        vo.setSubtitle("事件 · " + (event.getEventType() != null ? event.getEventType() : "追踪")
                + " · " + (event.getRegion() != null ? event.getRegion() : "-"));
        vo.setRoute("/events/" + event.getId());
        return vo;
    }
}

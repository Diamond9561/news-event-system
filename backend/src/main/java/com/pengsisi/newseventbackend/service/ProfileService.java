package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.dto.FavoriteEventVO;
import com.pengsisi.newseventbackend.dto.NewsBriefVO;
import com.pengsisi.newseventbackend.dto.ProfileVO;
import com.pengsisi.newseventbackend.dto.UserInfoVO;
import com.pengsisi.newseventbackend.entity.Event;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsSource;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.NewsSourceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final AuthService authService;
    private final FavoriteService favoriteService;
    private final NewsMapper newsMapper;
    private final NewsSourceMapper newsSourceMapper;

    public ProfileVO getProfile(Long userId) {
        UserInfoVO user = authService.getCurrentUser(userId);
        ProfileVO vo = new ProfileVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRoleCode(user.getRoleCode());
        vo.setFavorites(favoriteService.myFavorites(userId).stream()
                .map(this::toFavoriteVO)
                .toList());
        return vo;
    }

    private FavoriteEventVO toFavoriteVO(Event event) {
        FavoriteEventVO vo = new FavoriteEventVO();
        vo.setId(event.getId());
        vo.setEventName(event.getEventName());
        vo.setEventType(event.getEventType());
        vo.setRegion(event.getRegion());
        vo.setStartTime(event.getStartTime());
        vo.setFocusLevel(event.getFocusLevel());
        vo.setStatus(event.getStatus());
        vo.setLatestProgress(event.getLatestProgress());

        News latest = newsMapper.selectOne(
                new LambdaQueryWrapper<News>()
                        .eq(News::getEventId, event.getId())
                        .eq(News::getStatus, "published")
                        .orderByDesc(News::getPublishTime)
                        .orderByDesc(News::getId)
                        .last("LIMIT 1")
        );
        if (latest != null) {
            NewsBriefVO brief = new NewsBriefVO();
            brief.setId(latest.getId());
            brief.setTitle(latest.getTitle());
            brief.setSummary(latest.getSummary());
            brief.setSourceUrl(latest.getSourceUrl());
            brief.setPublishTime(latest.getPublishTime());
            if (latest.getSourceId() != null) {
                NewsSource source = newsSourceMapper.selectById(latest.getSourceId());
                if (source != null) {
                    brief.setSourceName(source.getSourceName());
                }
            }
            vo.setLatestNews(brief);
        }
        return vo;
    }
}

package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.dto.FavoriteEventVO;
import com.pengsisi.newseventbackend.dto.NewsBriefVO;
import com.pengsisi.newseventbackend.dto.ProfileVO;
import com.pengsisi.newseventbackend.dto.UserInfoVO;
import com.pengsisi.newseventbackend.entity.Event;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsCategory;
import com.pengsisi.newseventbackend.entity.NewsSource;
import com.pengsisi.newseventbackend.mapper.NewsCategoryMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.NewsSourceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final AuthService authService;
    private final FavoriteService favoriteService;
    private final NewsMapper newsMapper;
    private final NewsSourceMapper newsSourceMapper;
    private final NewsCategoryMapper newsCategoryMapper;

    public ProfileVO getProfile(Long userId) {
        UserInfoVO user = authService.getCurrentUser(userId);
        ProfileVO vo = new ProfileVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRoleCode(user.getRoleCode());
        List<Event> favorites = favoriteService.myFavorites(userId);
        vo.setFavorites(favorites.stream().map(this::toFavoriteVO).toList());
        vo.setRecommendedNews(buildRecommendedNews(favorites));
        return vo;
    }

    private List<NewsBriefVO> buildRecommendedNews(List<Event> favorites) {
        if (favorites.isEmpty()) {
            return List.of();
        }
        List<Long> eventIds = favorites.stream().map(Event::getId).toList();
        List<News> favoriteNews = newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .select(News::getCategoryId)
                        .eq(News::getStatus, "published")
                        .in(News::getEventId, eventIds)
        );
        Set<Long> categoryIds = favoriteNews.stream()
                .map(News::getCategoryId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        if (categoryIds.isEmpty()) {
            return List.of();
        }
        List<News> recommended = newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .eq(News::getStatus, "published")
                        .in(News::getCategoryId, categoryIds)
                        .last("ORDER BY (region = '中国') DESC, publish_time DESC, id DESC LIMIT 6")
        );
        return recommended.stream().map(this::toNewsBrief).toList();
    }

    private NewsBriefVO toNewsBrief(News news) {
        NewsBriefVO brief = new NewsBriefVO();
        brief.setId(news.getId());
        brief.setTitle(news.getTitle());
        brief.setSummary(news.getSummary());
        brief.setSourceUrl(news.getSourceUrl());
        brief.setCoverImage(news.getCoverImage());
        brief.setPublishTime(news.getPublishTime());
        if (news.getSourceId() != null) {
            NewsSource source = newsSourceMapper.selectById(news.getSourceId());
            if (source != null) {
                brief.setSourceName(source.getSourceName());
            }
        }
        if (news.getCategoryId() != null) {
            NewsCategory category = newsCategoryMapper.selectById(news.getCategoryId());
            if (category != null) {
                brief.setCategoryName(category.getCategoryName());
            }
        }
        return brief;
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
            vo.setLatestNews(toNewsBrief(latest));
        }
        return vo;
    }
}

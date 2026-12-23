package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.AdminOverviewVO;
import com.pengsisi.newseventbackend.dto.AnalystStatsVO;
import com.pengsisi.newseventbackend.dto.FollowVO;
import com.pengsisi.newseventbackend.dto.FavoriteEventVO;
import com.pengsisi.newseventbackend.dto.LoginRecordVO;
import com.pengsisi.newseventbackend.dto.NewsBriefVO;
import com.pengsisi.newseventbackend.dto.NewsTrendVO;
import com.pengsisi.newseventbackend.dto.PasswordChangeRequest;
import com.pengsisi.newseventbackend.dto.ProfileUpdateRequest;
import com.pengsisi.newseventbackend.dto.ProfileVO;
import com.pengsisi.newseventbackend.dto.UserInfoVO;
import com.pengsisi.newseventbackend.dto.ViewHistoryVO;
import com.pengsisi.newseventbackend.entity.Event;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsCategory;
import com.pengsisi.newseventbackend.entity.NewsSource;
import com.pengsisi.newseventbackend.entity.NewsTag;
import com.pengsisi.newseventbackend.entity.SysUser;
import com.pengsisi.newseventbackend.mapper.EventMapper;
import com.pengsisi.newseventbackend.mapper.NewsCategoryMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.NewsSourceMapper;
import com.pengsisi.newseventbackend.mapper.NewsTagMapper;
import com.pengsisi.newseventbackend.mapper.OperationLogMapper;
import com.pengsisi.newseventbackend.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final AuthService authService;
    private final FavoriteService favoriteService;
    private final FollowService followService;
    private final ViewHistoryService viewHistoryService;
    private final LoginRecordService loginRecordService;
    private final AnalystExportService analystExportService;
    private final NotificationService notificationService;
    private final NewsMapper newsMapper;
    private final NewsSourceMapper newsSourceMapper;
    private final NewsCategoryMapper newsCategoryMapper;
    private final NewsTagMapper newsTagMapper;
    private final EventMapper eventMapper;
    private final SysUserMapper sysUserMapper;
    private final OperationLogMapper operationLogMapper;

    public ProfileVO getProfile(Long userId) {
        UserInfoVO user = authService.getCurrentUser(userId);
        ProfileVO vo = new ProfileVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRoleCode(user.getRoleCode());
        vo.setAvatar("/images/avatar-default.svg");
        SysUser sysUser = sysUserMapper.selectById(userId);
        vo.setCreateTime(sysUser != null ? sysUser.getCreateTime() : null);

        List<Event> favorites = "ADMIN".equals(user.getRoleCode())
                ? List.of()
                : favoriteService.myFavorites(userId);
        vo.setFavorites(favorites.stream().map(this::toFavoriteVO).toList());
        vo.setRecommendedNews("USER".equals(user.getRoleCode())
                ? buildRecommendedNews(userId, favorites)
                : List.of());
        return vo;
    }

    public void updateProfile(Long userId, ProfileUpdateRequest req) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        user.setRealName(req.getRealName().trim());
        sysUserMapper.updateById(user);
    }

    public void changePassword(Long userId, PasswordChangeRequest req) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        String oldMd5 = md5(req.getOldPassword());
        if (!oldMd5.equals(user.getPassword())) {
            throw new BizException(400, "旧密码不正确");
        }
        if (req.getNewPassword().equals(req.getOldPassword())) {
            throw new BizException(400, "新密码不能与旧密码相同");
        }
        user.setPassword(md5(req.getNewPassword()));
        sysUserMapper.updateById(user);
    }

    public List<ViewHistoryVO> history(Long userId) {
        return viewHistoryService.list(userId);
    }

    public void clearHistory(Long userId) {
        viewHistoryService.clear(userId);
    }

    public List<LoginRecordVO> recentLogins(Long userId) {
        return loginRecordService.recent(userId);
    }

    public AdminOverviewVO adminOverview(Long userId) {
        AdminOverviewVO vo = new AdminOverviewVO();
        vo.setUserCount(sysUserMapper.selectCount(null));
        vo.setNewsCount(newsMapper.selectCount(null));
        vo.setEventCount(eventMapper.selectCount(null));
        vo.setCategoryCount(newsCategoryMapper.selectCount(null));
        vo.setLogCount(operationLogMapper.selectCount(null));
        vo.setPendingCount(newsMapper.selectCount(
                new LambdaQueryWrapper<News>().eq(News::getStatus, "pending")
        ));
        vo.setUnreadNotificationCount(notificationService.countUnread(userId));
        return vo;
    }

    public AnalystStatsVO analystStats(Long userId) {
        List<FollowVO> follows = followService.list(userId);
        AnalystStatsVO vo = new AnalystStatsVO();
        vo.setFollowTotalCount((long) follows.size());
        vo.setFollowedEventCount(follows.stream().filter(f -> "EVENT".equals(f.getTargetType())).count());
        vo.setFollowedCategoryCount(follows.stream().filter(f -> "CATEGORY".equals(f.getTargetType())).count());
        vo.setFollowedTopicCount(follows.stream().filter(f -> "TAG".equals(f.getTargetType())).count());
        vo.setSpecialCount(follows.stream().filter(f -> Boolean.TRUE.equals(f.getSpecial())).count());
        vo.setExportCount(analystExportService.count(userId));
        vo.setTopicNewsTrend(buildFollowTrend(follows));
        return vo;
    }

    private List<NewsBriefVO> buildRecommendedNews(Long userId, List<Event> favorites) {
        Set<Long> categoryIds = new HashSet<>();
        for (Event event : favorites) {
            categoryIds.addAll(categoryIdsOfEvent(event.getId()));
        }
        List<FollowVO> follows = followService.list(userId);
        for (FollowVO follow : follows) {
            String type = follow.getTargetType();
            if ("CATEGORY".equals(type)) {
                categoryIds.add(follow.getTargetId());
            } else if ("EVENT".equals(type)) {
                categoryIds.addAll(categoryIdsOfEvent(follow.getTargetId()));
            } else if ("NEWS".equals(type)) {
                News news = newsMapper.selectById(follow.getTargetId());
                if (news != null && news.getCategoryId() != null) {
                    categoryIds.add(news.getCategoryId());
                }
            } else if ("TAG".equals(type)) {
                categoryIds.addAll(categoryIdsOfTag(follow.getTargetId()));
            }
        }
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

    private List<Long> categoryIdsOfEvent(Long eventId) {
        return newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .select(News::getCategoryId)
                        .eq(News::getEventId, eventId)
                        .eq(News::getStatus, "published")
        ).stream().map(News::getCategoryId).filter(id -> id != null).distinct().toList();
    }

    private List<Long> categoryIdsOfTag(Long tagId) {
        List<Long> newsIds = newsTagMapper.selectList(
                new LambdaQueryWrapper<NewsTag>().eq(NewsTag::getTagId, tagId)
        ).stream().map(NewsTag::getNewsId).toList();
        if (newsIds.isEmpty()) {
            return List.of();
        }
        return newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .select(News::getCategoryId)
                        .in(News::getId, newsIds)
                        .eq(News::getStatus, "published")
        ).stream().map(News::getCategoryId).filter(id -> id != null).distinct().toList();
    }

    private List<NewsTrendVO> buildFollowTrend(List<FollowVO> follows) {
        Set<Long> newsIds = new HashSet<>();
        for (FollowVO follow : follows) {
            String type = follow.getTargetType();
            if ("NEWS".equals(type)) {
                newsIds.add(follow.getTargetId());
            } else if ("EVENT".equals(type)) {
                List<Long> ids = newsMapper.selectList(
                        new LambdaQueryWrapper<News>()
                                .select(News::getId)
                                .eq(News::getEventId, follow.getTargetId())
                                .eq(News::getStatus, "published")
                ).stream().map(News::getId).toList();
                newsIds.addAll(ids);
            } else if ("CATEGORY".equals(type)) {
                NewsCategory category = newsCategoryMapper.selectById(follow.getTargetId());
                LambdaQueryWrapper<News> wrapper = new LambdaQueryWrapper<News>()
                        .select(News::getId)
                        .eq(News::getStatus, "published");
                if (category != null && !"news".equals(category.getCategoryCode())) {
                    wrapper.eq(News::getCategoryId, category.getId());
                }
                newsIds.addAll(newsMapper.selectList(wrapper).stream().map(News::getId).toList());
            } else if ("TAG".equals(type)) {
                List<Long> tagNewsIds = newsTagMapper.selectList(
                        new LambdaQueryWrapper<NewsTag>().eq(NewsTag::getTagId, follow.getTargetId())
                ).stream().map(NewsTag::getNewsId).toList();
                if (!tagNewsIds.isEmpty()) {
                    newsIds.addAll(newsMapper.selectList(
                            new LambdaQueryWrapper<News>()
                                    .select(News::getId)
                                    .in(News::getId, tagNewsIds)
                                    .eq(News::getStatus, "published")
                    ).stream().map(News::getId).toList());
                }
            }
        }
        ZoneId zone = ZoneId.of("Asia/Shanghai");
        LocalDate today = LocalDate.now(zone);
        LocalDate start = today.minusDays(6);
        LocalDateTime startTime = start.atStartOfDay();
        LocalDateTime endExclusive = today.plusDays(1).atStartOfDay();
        List<News> newsList = newsIds.isEmpty()
                ? List.of()
                : newsMapper.selectList(
                        new LambdaQueryWrapper<News>()
                                .in(News::getId, newsIds)
                                .eq(News::getStatus, "published")
                                .ge(News::getPublishTime, startTime)
                                .lt(News::getPublishTime, endExclusive)
                );
        var dayCount = newsList.stream()
                .map(News::getPublishTime)
                .filter(time -> time != null)
                .collect(Collectors.groupingBy(LocalDateTime::toLocalDate, Collectors.counting()));
        List<NewsTrendVO> trend = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate day = start.plusDays(i);
            trend.add(new NewsTrendVO(day.toString(), dayCount.getOrDefault(day, 0L)));
        }
        return trend;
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
        vo.setCoverImage(event.getCoverImage());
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

    private String md5(String raw) {
        return DigestUtils.md5DigestAsHex(raw.getBytes(StandardCharsets.UTF_8));
    }
}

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
import com.pengsisi.newseventbackend.dto.StatCountVO;
import com.pengsisi.newseventbackend.dto.UserInfoVO;
import com.pengsisi.newseventbackend.dto.ViewHistoryVO;
import com.pengsisi.newseventbackend.entity.AnalystExportRecord;
import com.pengsisi.newseventbackend.entity.Event;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsCategory;
import com.pengsisi.newseventbackend.entity.NewsSource;
import com.pengsisi.newseventbackend.entity.NewsTag;
import com.pengsisi.newseventbackend.entity.SysLoginRecord;
import com.pengsisi.newseventbackend.entity.SysRole;
import com.pengsisi.newseventbackend.entity.SysUser;
import com.pengsisi.newseventbackend.entity.UserViewHistory;
import com.pengsisi.newseventbackend.mapper.AnalystExportRecordMapper;
import com.pengsisi.newseventbackend.mapper.EventMapper;
import com.pengsisi.newseventbackend.mapper.NewsCategoryMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.NewsSourceMapper;
import com.pengsisi.newseventbackend.mapper.NewsTagMapper;
import com.pengsisi.newseventbackend.mapper.OperationLogMapper;
import com.pengsisi.newseventbackend.mapper.SysLoginRecordMapper;
import com.pengsisi.newseventbackend.mapper.SysRoleMapper;
import com.pengsisi.newseventbackend.mapper.SysUserMapper;
import com.pengsisi.newseventbackend.mapper.UserViewHistoryMapper;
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
import java.util.Map;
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
    private final SysRoleMapper sysRoleMapper;
    private final SysLoginRecordMapper sysLoginRecordMapper;
    private final UserViewHistoryMapper userViewHistoryMapper;
    private final AnalystExportRecordMapper analystExportRecordMapper;
    private final OperationLogMapper operationLogMapper;

    public ProfileVO getProfile(Long userId) {
        UserInfoVO user = authService.getCurrentUser(userId);
        ProfileVO vo = new ProfileVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRoleCode(user.getRoleCode());
        SysUser sysUser = sysUserMapper.selectById(userId);
        if (sysUser != null) {
            vo.setAvatar(StringUtils.hasText(sysUser.getAvatar()) ? sysUser.getAvatar() : "/images/avatar-default.svg");
            vo.setDepartment(sysUser.getDepartment());
            vo.setContact(sysUser.getContact());
            vo.setBio(sysUser.getBio());
            vo.setAccountStatus(sysUser.getStatus());
            vo.setCreateTime(sysUser.getCreateTime());
        } else {
            vo.setAvatar("/images/avatar-default.svg");
        }
        vo.setLastLoginTime(loginRecordService.latestTime(userId));

        List<Event> favorites = "ADMIN".equals(user.getRoleCode())
                ? List.of()
                : favoriteService.myFavorites(userId);
        vo.setFavorites(favorites.stream().map(this::toFavoriteVO).toList());
        vo.setRecommendedNews("USER".equals(user.getRoleCode())
                ? buildRecommendedNews(userId, favorites)
                : List.of());
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateProfile(Long userId, ProfileUpdateRequest req) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        user.setRealName(req.getRealName().trim());
        String avatar = req.getAvatar() == null ? "" : req.getAvatar().trim();
        user.setAvatar(StringUtils.hasText(avatar) ? avatar : "/images/avatar-default.svg");
        user.setDepartment(trimToNull(req.getDepartment()));
        user.setContact(trimToNull(req.getContact()));
        user.setBio(trimToNull(req.getBio()));
        sysUserMapper.updateById(user);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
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
        long userCount = sysUserMapper.selectCount(null);
        vo.setUserCount(userCount);
        vo.setNewsCount(newsMapper.selectCount(null));
        vo.setPublishedCount(newsMapper.selectCount(
                new LambdaQueryWrapper<News>().eq(News::getStatus, "published")
        ));
        vo.setEventCount(eventMapper.selectCount(null));
        vo.setSourceCount(newsSourceMapper.selectCount(null));
        vo.setCategoryCount(newsCategoryMapper.selectCount(null));
        vo.setLogCount(operationLogMapper.selectCount(null));
        vo.setPendingCount(newsMapper.selectCount(
                new LambdaQueryWrapper<News>().eq(News::getStatus, "pending")
        ));
        vo.setUnreadNotificationCount(notificationService.countUnread(userId));

        List<SysRole> roles = sysRoleMapper.selectList(null);
        Map<Long, Long> roleCounts = sysUserMapper.selectList(null).stream()
                .collect(Collectors.groupingBy(SysUser::getRoleId, Collectors.counting()));
        List<StatCountVO> roleDistribution = new ArrayList<>();
        for (SysRole role : roles) {
            long count = roleCounts.getOrDefault(role.getId(), 0L);
            if (count > 0) {
                roleDistribution.add(new StatCountVO(role.getRoleName(), count));
            }
        }
        vo.setRoleDistribution(roleDistribution);

        Map<String, String> statusLabels = Map.of(
                "published", "已发布",
                "pending", "待审核",
                "draft", "草稿",
                "rejected", "被驳回",
                "offline", "已下线"
        );
        List<News> allNews = newsMapper.selectList(null);
        Map<String, Long> statusCounts = allNews.stream()
                .filter(n -> n.getStatus() != null)
                .collect(Collectors.groupingBy(News::getStatus, Collectors.counting()));
        List<StatCountVO> newsStatusDistribution = new ArrayList<>();
        for (Map.Entry<String, String> entry : statusLabels.entrySet()) {
            long count = statusCounts.getOrDefault(entry.getKey(), 0L);
            if (count > 0) {
                newsStatusDistribution.add(new StatCountVO(entry.getValue(), count));
            }
        }
        vo.setNewsStatusDistribution(newsStatusDistribution);
        vo.setNewsTrend7(buildNewsCreateTrend(allNews, 7));
        vo.setNewsTrend30(buildNewsCreateTrend(allNews, 30));

        ZoneId zone = ZoneId.of("Asia/Shanghai");
        LocalDate today = LocalDate.now(zone);
        vo.setActiveUserCount7(activeUserCount(today.minusDays(6).atStartOfDay()));
        vo.setActiveUserCount30(activeUserCount(today.minusDays(29).atStartOfDay()));
        return vo;
    }

    private List<NewsTrendVO> buildNewsCreateTrend(List<News> newsList, int days) {
        ZoneId zone = ZoneId.of("Asia/Shanghai");
        LocalDate today = LocalDate.now(zone);
        LocalDate start = today.minusDays(days - 1L);
        LocalDateTime startTime = start.atStartOfDay();
        LocalDateTime endExclusive = today.plusDays(1).atStartOfDay();
        Map<LocalDate, Long> dayCount = newsList.stream()
                .map(News::getCreateTime)
                .filter(t -> t != null && !t.isBefore(startTime) && t.isBefore(endExclusive))
                .collect(Collectors.groupingBy(LocalDateTime::toLocalDate, Collectors.counting()));
        List<NewsTrendVO> trend = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            LocalDate day = start.plusDays(i);
            trend.add(new NewsTrendVO(day.toString(), dayCount.getOrDefault(day, 0L)));
        }
        return trend;
    }

    private long activeUserCount(LocalDateTime startTime) {
        return sysLoginRecordMapper.selectList(
                new LambdaQueryWrapper<SysLoginRecord>().ge(SysLoginRecord::getLoginTime, startTime)
        ).stream().map(SysLoginRecord::getUserId).distinct().count();
    }

    public AnalystStatsVO analystStats(Long userId) {
        List<FollowVO> follows = followService.list(userId);
        AnalystStatsVO vo = new AnalystStatsVO();
        vo.setFollowTotalCount((long) follows.size());
        long eventCount = follows.stream().filter(f -> "EVENT".equals(f.getTargetType())).count();
        long categoryCount = follows.stream().filter(f -> "CATEGORY".equals(f.getTargetType())).count();
        long topicCount = follows.stream().filter(f -> "TAG".equals(f.getTargetType())).count();
        vo.setFollowedEventCount(eventCount);
        vo.setFollowedCategoryCount(categoryCount);
        vo.setFollowedTopicCount(topicCount);
        vo.setSpecialCount(follows.stream().filter(f -> Boolean.TRUE.equals(f.getSpecial())).count());
        vo.setFavoriteCount("ADMIN".equals(currentRoleCode(userId)) ? 0L
                : (long) favoriteService.myFavorites(userId).size());
        vo.setExportCount(analystExportService.count(userId));
        vo.setTopicNewsTrend(buildFollowTrend(follows));

        ZoneId zone = ZoneId.of("Asia/Shanghai");
        LocalDate today = LocalDate.now(zone);
        LocalDateTime monthStart = today.withDayOfMonth(1).atStartOfDay();
        LocalDateTime nextMonthStart = today.withDayOfMonth(1).plusMonths(1).atStartOfDay();
        List<AnalystExportRecord> exports = analystExportRecordMapper.selectList(
                new LambdaQueryWrapper<AnalystExportRecord>()
                        .eq(AnalystExportRecord::getUserId, userId)
                        .ge(AnalystExportRecord::getCreateTime, today.minusDays(29).atStartOfDay())
        );
        List<UserViewHistory> views = userViewHistoryMapper.selectList(
                new LambdaQueryWrapper<UserViewHistory>()
                        .eq(UserViewHistory::getUserId, userId)
                        .ge(UserViewHistory::getViewTime, today.minusDays(29).atStartOfDay())
        );
        vo.setMonthExportCount(analystExportRecordMapper.selectCount(
                new LambdaQueryWrapper<AnalystExportRecord>()
                        .eq(AnalystExportRecord::getUserId, userId)
                        .ge(AnalystExportRecord::getCreateTime, monthStart)
                        .lt(AnalystExportRecord::getCreateTime, nextMonthStart)
        ));
        vo.setMonthViewCount(userViewHistoryMapper.selectCount(
                new LambdaQueryWrapper<UserViewHistory>()
                        .eq(UserViewHistory::getUserId, userId)
                        .ge(UserViewHistory::getViewTime, monthStart)
                        .lt(UserViewHistory::getViewTime, nextMonthStart)
        ));

        List<StatCountVO> followTypes = new ArrayList<>();
        if (eventCount > 0) followTypes.add(new StatCountVO("事件", eventCount));
        if (categoryCount > 0) followTypes.add(new StatCountVO("分类", categoryCount));
        if (topicCount > 0) followTypes.add(new StatCountVO("主题", topicCount));
        vo.setFollowTypeStats(followTypes);
        vo.setFollowCategoryStats(buildFollowCategoryStats(follows));
        vo.setFollowEvents(follows.stream().filter(f -> "EVENT".equals(f.getTargetType())).toList());
        vo.setActivityTrend7(buildActivityTrend(views, exports, 7));
        vo.setActivityTrend30(buildActivityTrend(views, exports, 30));
        return vo;
    }

    private String currentRoleCode(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            return "";
        }
        SysRole role = sysRoleMapper.selectById(user.getRoleId());
        return role != null ? role.getRoleCode() : "";
    }

    private List<StatCountVO> buildFollowCategoryStats(List<FollowVO> follows) {
        Map<Long, Long> counts = new java.util.HashMap<>();
        for (FollowVO follow : follows) {
            String type = follow.getTargetType();
            if ("CATEGORY".equals(type)) {
                counts.merge(follow.getTargetId(), 1L, Long::sum);
            } else if ("NEWS".equals(type)) {
                News news = newsMapper.selectById(follow.getTargetId());
                if (news != null && news.getCategoryId() != null) {
                    counts.merge(news.getCategoryId(), 1L, Long::sum);
                }
            } else if ("EVENT".equals(type)) {
                for (Long categoryId : categoryIdsOfEvent(follow.getTargetId())) {
                    counts.merge(categoryId, 1L, Long::sum);
                }
            } else if ("TAG".equals(type)) {
                for (Long categoryId : categoryIdsOfTag(follow.getTargetId())) {
                    counts.merge(categoryId, 1L, Long::sum);
                }
            }
        }
        if (counts.isEmpty()) {
            return List.of();
        }
        List<StatCountVO> result = new ArrayList<>();
        for (NewsCategory category : newsCategoryMapper.selectList(
                new LambdaQueryWrapper<NewsCategory>().orderByAsc(NewsCategory::getSortOrder).orderByAsc(NewsCategory::getId))) {
            long count = counts.getOrDefault(category.getId(), 0L);
            if (count > 0) {
                result.add(new StatCountVO(category.getCategoryName(), count));
            }
        }
        return result;
    }

    private List<NewsTrendVO> buildActivityTrend(List<UserViewHistory> views, List<AnalystExportRecord> exports, int days) {
        ZoneId zone = ZoneId.of("Asia/Shanghai");
        LocalDate today = LocalDate.now(zone);
        LocalDate start = today.minusDays(days - 1L);
        LocalDateTime startTime = start.atStartOfDay();
        LocalDateTime endExclusive = today.plusDays(1).atStartOfDay();
        Map<LocalDate, Long> dayCount = new java.util.HashMap<>();
        views.stream().map(UserViewHistory::getViewTime)
                .filter(t -> t != null && !t.isBefore(startTime) && t.isBefore(endExclusive))
                .forEach(t -> dayCount.merge(t.toLocalDate(), 1L, Long::sum));
        exports.stream().map(AnalystExportRecord::getCreateTime)
                .filter(t -> t != null && !t.isBefore(startTime) && t.isBefore(endExclusive))
                .forEach(t -> dayCount.merge(t.toLocalDate(), 1L, Long::sum));
        List<NewsTrendVO> trend = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            LocalDate day = start.plusDays(i);
            trend.add(new NewsTrendVO(day.toString(), dayCount.getOrDefault(day, 0L)));
        }
        return trend;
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

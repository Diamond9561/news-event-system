package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.FollowSaveRequest;
import com.pengsisi.newseventbackend.dto.FollowStateVO;
import com.pengsisi.newseventbackend.dto.FollowUpdateRequest;
import com.pengsisi.newseventbackend.dto.FollowVO;
import com.pengsisi.newseventbackend.entity.Event;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsCategory;
import com.pengsisi.newseventbackend.entity.NewsSource;
import com.pengsisi.newseventbackend.entity.NewsTag;
import com.pengsisi.newseventbackend.entity.Tag;
import com.pengsisi.newseventbackend.entity.UserFollow;
import com.pengsisi.newseventbackend.mapper.EventMapper;
import com.pengsisi.newseventbackend.mapper.NewsCategoryMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.NewsSourceMapper;
import com.pengsisi.newseventbackend.mapper.NewsTagMapper;
import com.pengsisi.newseventbackend.mapper.TagMapper;
import com.pengsisi.newseventbackend.mapper.UserFollowMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FollowService {

    private final UserFollowMapper userFollowMapper;
    private final NewsMapper newsMapper;
    private final EventMapper eventMapper;
    private final NewsCategoryMapper newsCategoryMapper;
    private final TagMapper tagMapper;
    private final NewsTagMapper newsTagMapper;
    private final NewsSourceMapper newsSourceMapper;

    public List<FollowVO> list(Long userId) {
        if (userId == null) {
            return List.of();
        }
        List<UserFollow> follows = userFollowMapper.selectList(
                new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getUserId, userId)
                        .orderByDesc(UserFollow::getIsSpecial)
                        .orderByDesc(UserFollow::getCreateTime)
                        .orderByDesc(UserFollow::getId)
        );
        List<FollowVO> result = new ArrayList<>();
        for (UserFollow follow : follows) {
            FollowVO vo = toVO(follow);
            if (vo != null) {
                result.add(vo);
            }
        }
        result.sort(Comparator
                .comparing((FollowVO vo) -> Boolean.TRUE.equals(vo.getSpecial()) ? 1 : 0, Comparator.reverseOrder())
                .thenComparing(vo -> Boolean.TRUE.equals(vo.getNewActivity()) ? 1 : 0, Comparator.reverseOrder())
                .thenComparing(FollowVO::getLatestActivityTime, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(FollowVO::getId, Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    public FollowStateVO check(Long userId, String targetType, Long targetId) {
        FollowStateVO state = new FollowStateVO();
        state.setFollowed(false);
        if (userId == null || targetId == null || !StringUtils.hasText(targetType)) {
            return state;
        }
        UserFollow follow = findByTarget(userId, normalizeType(targetType), targetId);
        if (follow != null) {
            state.setFollowed(true);
            state.setId(follow.getId());
            state.setSpecial(follow.getIsSpecial() != null && follow.getIsSpecial() == 1);
        }
        return state;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long add(Long userId, FollowSaveRequest req) {
        String type = normalizeType(req.getTargetType());
        validateTarget(type, req.getTargetId());
        UserFollow exist = findByTarget(userId, type, req.getTargetId());
        if (exist != null) {
            if (req.getSpecial() != null) {
                exist.setIsSpecial(req.getSpecial() ? 1 : 0);
                userFollowMapper.updateById(exist);
            }
            return exist.getId();
        }
        UserFollow follow = new UserFollow();
        follow.setUserId(userId);
        follow.setTargetType(type);
        follow.setTargetId(req.getTargetId());
        follow.setIsSpecial(req.getSpecial() != null && req.getSpecial() ? 1 : 0);
        userFollowMapper.insert(follow);
        return follow.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, Long userId, FollowUpdateRequest req) {
        UserFollow follow = getOwned(id, userId);
        if (req.getSpecial() != null) {
            follow.setIsSpecial(req.getSpecial() ? 1 : 0);
            userFollowMapper.updateById(follow);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long id, Long userId) {
        UserFollow follow = getOwned(id, userId);
        follow.setLastReadTime(LocalDateTime.now());
        userFollowMapper.updateById(follow);
    }

    @Transactional(rollbackFor = Exception.class)
    public void remove(Long id, Long userId) {
        getOwned(id, userId);
        userFollowMapper.deleteById(id);
    }

    private UserFollow getOwned(Long id, Long userId) {
        UserFollow follow = userFollowMapper.selectById(id);
        if (follow == null) {
            throw new BizException(404, "关注记录不存在");
        }
        if (userId == null || !userId.equals(follow.getUserId())) {
            throw new BizException(403, "只能操作自己的关注记录");
        }
        return follow;
    }

    private UserFollow findByTarget(Long userId, String targetType, Long targetId) {
        return userFollowMapper.selectOne(
                new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getUserId, userId)
                        .eq(UserFollow::getTargetType, targetType)
                        .eq(UserFollow::getTargetId, targetId)
        );
    }

    private String normalizeType(String targetType) {
        if (!StringUtils.hasText(targetType)) {
            throw new BizException(400, "关注对象类型不能为空");
        }
        String type = targetType.trim().toUpperCase();
        if (!List.of("NEWS", "EVENT", "CATEGORY", "TAG").contains(type)) {
            throw new BizException(400, "不支持的关注对象类型");
        }
        return type;
    }

    private void validateTarget(String type, Long targetId) {
        if (targetId == null) {
            throw new BizException(400, "关注对象ID不能为空");
        }
        boolean exists = switch (type) {
            case "NEWS" -> newsMapper.selectById(targetId) != null;
            case "EVENT" -> eventMapper.selectById(targetId) != null;
            case "CATEGORY" -> newsCategoryMapper.selectById(targetId) != null;
            case "TAG" -> tagMapper.selectById(targetId) != null;
            default -> false;
        };
        if (!exists) {
            throw new BizException(404, "关注对象不存在");
        }
    }

    private FollowVO toVO(UserFollow follow) {
        FollowVO vo = new FollowVO();
        vo.setId(follow.getId());
        vo.setTargetType(follow.getTargetType());
        vo.setTargetId(follow.getTargetId());
        vo.setSpecial(follow.getIsSpecial() != null && follow.getIsSpecial() == 1);
        vo.setLastReadTime(follow.getLastReadTime());
        vo.setCreateTime(follow.getCreateTime());
        LocalDateTime latest = null;

        if ("NEWS".equals(follow.getTargetType())) {
            News news = newsMapper.selectById(follow.getTargetId());
            if (news == null) {
                return null;
            }
            vo.setTitle(news.getTitle());
            vo.setSummary(news.getSummary());
            vo.setCoverImage(news.getCoverImage());
            vo.setRoute("/news/" + news.getId());
            String subtitle = "";
            if (news.getCategoryId() != null) {
                NewsCategory category = newsCategoryMapper.selectById(news.getCategoryId());
                if (category != null) {
                    subtitle = category.getCategoryName();
                }
            }
            if (news.getSourceId() != null) {
                NewsSource source = newsSourceMapper.selectById(news.getSourceId());
                if (source != null) {
                    subtitle = subtitle.isBlank() ? source.getSourceName() : subtitle + " · " + source.getSourceName();
                }
            }
            vo.setSubtitle(subtitle);
            latest = news.getPublishTime() != null ? news.getPublishTime() : news.getUpdateTime();
        } else if ("EVENT".equals(follow.getTargetType())) {
            Event event = eventMapper.selectById(follow.getTargetId());
            if (event == null) {
                return null;
            }
            vo.setTitle(event.getEventName());
            vo.setSummary(event.getLatestProgress() != null ? event.getLatestProgress() : event.getDescription());
            vo.setCoverImage(event.getCoverImage());
            vo.setSubtitle("事件 · " + safe(event.getEventType()) + " · " + safe(event.getRegion()));
            vo.setRoute("/events/" + event.getId());
            News latestNews = latestNewsForEvent(event.getId());
            latest = latestNews != null ? latestNews.getPublishTime() : event.getUpdateTime();
        } else if ("CATEGORY".equals(follow.getTargetType())) {
            NewsCategory category = newsCategoryMapper.selectById(follow.getTargetId());
            if (category == null) {
                return null;
            }
            News latestNews = latestNewsForCategory(category);
            vo.setTitle(category.getCategoryName());
            vo.setSubtitle("分类");
            vo.setSummary(latestNews != null ? latestNews.getTitle() : "暂无已发布新闻");
            vo.setCoverImage(latestNews != null ? latestNews.getCoverImage() : null);
            vo.setRoute("/category/" + category.getId());
            latest = latestNews != null ? latestNews.getPublishTime() : null;
        } else {
            Tag tag = tagMapper.selectById(follow.getTargetId());
            if (tag == null) {
                return null;
            }
            News latestNews = latestNewsForTag(tag.getId());
            vo.setTitle(tag.getTagName());
            vo.setSubtitle("主题");
            vo.setSummary(latestNews != null ? latestNews.getTitle() : "暂无相关新闻");
            vo.setCoverImage(latestNews != null ? latestNews.getCoverImage() : null);
            vo.setRoute("/news?tagId=" + tag.getId());
            latest = latestNews != null ? latestNews.getPublishTime() : null;
        }

        vo.setLatestActivityTime(latest);
        LocalDateTime baseline = follow.getLastReadTime() != null
                ? follow.getLastReadTime()
                : follow.getCreateTime();
        vo.setNewActivity(latest != null && baseline != null && latest.isAfter(baseline));
        return vo;
    }

    private News latestNewsForEvent(Long eventId) {
        return newsMapper.selectOne(
                new LambdaQueryWrapper<News>()
                        .eq(News::getEventId, eventId)
                        .eq(News::getStatus, "published")
                        .orderByDesc(News::getPublishTime)
                        .orderByDesc(News::getId)
                        .last("LIMIT 1")
        );
    }

    private News latestNewsForCategory(NewsCategory category) {
        LambdaQueryWrapper<News> wrapper = new LambdaQueryWrapper<News>()
                .eq(News::getStatus, "published");
        if (!"news".equals(category.getCategoryCode())) {
            wrapper.eq(News::getCategoryId, category.getId());
        }
        wrapper.orderByDesc(News::getPublishTime).orderByDesc(News::getId).last("LIMIT 1");
        return newsMapper.selectOne(wrapper);
    }

    private News latestNewsForTag(Long tagId) {
        List<Long> newsIds = newsTagMapper.selectList(
                        new LambdaQueryWrapper<NewsTag>().eq(NewsTag::getTagId, tagId)
                ).stream()
                .map(NewsTag::getNewsId)
                .toList();
        if (newsIds.isEmpty()) {
            return null;
        }
        return newsMapper.selectOne(
                new LambdaQueryWrapper<News>()
                        .eq(News::getStatus, "published")
                        .in(News::getId, newsIds)
                        .orderByDesc(News::getPublishTime)
                        .orderByDesc(News::getId)
                        .last("LIMIT 1")
        );
    }

    private String safe(String value) {
        return StringUtils.hasText(value) ? value : "-";
    }
}

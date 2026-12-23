package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.NotificationListVO;
import com.pengsisi.newseventbackend.dto.NotificationVO;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsTag;
import com.pengsisi.newseventbackend.entity.SysRole;
import com.pengsisi.newseventbackend.entity.SysUser;
import com.pengsisi.newseventbackend.entity.UserFollow;
import com.pengsisi.newseventbackend.entity.UserNotification;
import com.pengsisi.newseventbackend.mapper.NewsTagMapper;
import com.pengsisi.newseventbackend.mapper.SysRoleMapper;
import com.pengsisi.newseventbackend.mapper.SysUserMapper;
import com.pengsisi.newseventbackend.mapper.UserFollowMapper;
import com.pengsisi.newseventbackend.mapper.UserNotificationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final UserNotificationMapper userNotificationMapper;
    private final UserFollowMapper userFollowMapper;
    private final NewsTagMapper newsTagMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserMapper sysUserMapper;

    public NotificationListVO list(Long userId) {
        NotificationListVO vo = new NotificationListVO();
        if (userId == null) {
            vo.setUnreadCount(0L);
            vo.setList(List.of());
            return vo;
        }
        List<NotificationVO> list = userNotificationMapper.selectList(
                        new LambdaQueryWrapper<UserNotification>()
                                .eq(UserNotification::getUserId, userId)
                                .orderByDesc(UserNotification::getCreateTime)
                                .orderByDesc(UserNotification::getId)
                                .last("LIMIT 50")
                ).stream().map(this::toVO).toList();
        vo.setUnreadCount(countUnread(userId));
        vo.setList(list);
        return vo;
    }

    public Long countUnread(Long userId) {
        if (userId == null) {
            return 0L;
        }
        return userNotificationMapper.selectCount(
                new LambdaQueryWrapper<UserNotification>()
                        .eq(UserNotification::getUserId, userId)
                        .eq(UserNotification::getIsRead, 0)
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long id, Long userId) {
        UserNotification notification = userNotificationMapper.selectById(id);
        if (notification == null) {
            throw new BizException(404, "通知不存在");
        }
        if (userId == null || !userId.equals(notification.getUserId())) {
            throw new BizException(403, "只能操作自己的通知");
        }
        if (notification.getIsRead() == null || notification.getIsRead() == 0) {
            notification.setIsRead(1);
            userNotificationMapper.updateById(notification);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void markAllRead(Long userId) {
        if (userId == null) {
            return;
        }
        userNotificationMapper.update(
                null,
                new LambdaUpdateWrapper<UserNotification>()
                        .eq(UserNotification::getUserId, userId)
                        .eq(UserNotification::getIsRead, 0)
                        .set(UserNotification::getIsRead, 1)
        );
    }

    public void create(Long userId, String type, String title, String content, String targetType, Long targetId) {
        if (userId == null || !StringUtils.hasText(title)) {
            return;
        }
        UserNotification notification = new UserNotification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setTargetType(targetType);
        notification.setTargetId(targetId);
        notification.setIsRead(0);
        userNotificationMapper.insert(notification);
    }

    public void notifyRole(String roleCode, String type, String title, String content, String targetType, Long targetId) {
        SysRole role = sysRoleMapper.selectOne(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, roleCode)
        );
        if (role == null) {
            return;
        }
        List<SysUser> users = sysUserMapper.selectList(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getRoleId, role.getId())
                        .eq(SysUser::getStatus, 1)
        );
        for (SysUser user : users) {
            create(user.getId(), type, title, content, targetType, targetId);
        }
    }

    public void notifyFollowers(News news) {
        if (news == null || !"published".equals(news.getStatus())) {
            return;
        }
        Set<Long> userIds = new HashSet<>();
        if (news.getEventId() != null) {
            collectFollowerIds(userIds, "EVENT", news.getEventId());
        }
        if (news.getCategoryId() != null) {
            collectFollowerIds(userIds, "CATEGORY", news.getCategoryId());
        }
        List<NewsTag> tagRelations = newsTagMapper.selectList(
                new LambdaQueryWrapper<NewsTag>().eq(NewsTag::getNewsId, news.getId())
        );
        if (!tagRelations.isEmpty()) {
            List<Long> tagIds = tagRelations.stream().map(NewsTag::getTagId).toList();
            List<UserFollow> follows = userFollowMapper.selectList(
                    new LambdaQueryWrapper<UserFollow>()
                            .eq(UserFollow::getTargetType, "TAG")
                            .in(UserFollow::getTargetId, tagIds)
            );
            follows.forEach(follow -> userIds.add(follow.getUserId()));
        }
        for (Long userId : userIds) {
            create(userId, "FOLLOW_UPDATE", "关注内容有新动态",
                    "《" + news.getTitle() + "》已发布，点击查看详情。", "NEWS", news.getId());
        }
    }

    private void collectFollowerIds(Set<Long> userIds, String targetType, Long targetId) {
        List<UserFollow> follows = userFollowMapper.selectList(
                new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getTargetType, targetType)
                        .eq(UserFollow::getTargetId, targetId)
        );
        follows.forEach(follow -> userIds.add(follow.getUserId()));
    }

    private NotificationVO toVO(UserNotification notification) {
        NotificationVO vo = new NotificationVO();
        vo.setId(notification.getId());
        vo.setType(notification.getType());
        vo.setTitle(notification.getTitle());
        vo.setContent(notification.getContent());
        vo.setTargetType(notification.getTargetType());
        vo.setTargetId(notification.getTargetId());
        vo.setIsRead(notification.getIsRead());
        vo.setCreateTime(notification.getCreateTime());
        return vo;
    }
}

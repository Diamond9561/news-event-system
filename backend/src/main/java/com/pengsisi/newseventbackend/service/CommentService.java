package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.CommentRequest;
import com.pengsisi.newseventbackend.dto.CommentVO;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsComment;
import com.pengsisi.newseventbackend.entity.SysUser;
import com.pengsisi.newseventbackend.entity.UserLike;
import com.pengsisi.newseventbackend.mapper.NewsCommentMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.SysUserMapper;
import com.pengsisi.newseventbackend.mapper.UserLikeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentService {
    private final NewsCommentMapper commentMapper;
    private final NewsMapper newsMapper;
    private final SysUserMapper userMapper;
    private final UserLikeMapper likeMapper;
    private final SensitiveWordService sensitiveWordService;
    private final PointsService pointsService;
    private final NotificationService notificationService;
    private final SysRolePermissionService rolePermissionService;

    public List<CommentVO> listApproved(Long newsId, Long currentUserId) {
        List<NewsComment> comments = commentMapper.selectList(
                new LambdaQueryWrapper<NewsComment>()
                        .eq(NewsComment::getNewsId, newsId)
                        .eq(NewsComment::getAuditStatus, "approved")
                        .orderByAsc(NewsComment::getCreateTime)
                        .orderByAsc(NewsComment::getId)
        );
        return toTree(comments, currentUserId);
    }

    public List<CommentVO> listForModeration(Long newsId, Long currentUserId) {
        List<NewsComment> comments = commentMapper.selectList(
                new LambdaQueryWrapper<NewsComment>()
                        .eq(NewsComment::getNewsId, newsId)
                        .orderByAsc(NewsComment::getCreateTime)
                        .orderByAsc(NewsComment::getId)
        );
        return toTree(comments, currentUserId);
    }

    public List<CommentVO> listMine(Long userId) {
        List<NewsComment> comments = commentMapper.selectList(
                new LambdaQueryWrapper<NewsComment>()
                        .eq(NewsComment::getUserId, userId)
                        .orderByDesc(NewsComment::getCreateTime)
                        .last("LIMIT 50")
        );
        return comments.stream().map(this::toVO).toList();
    }

    public List<CommentVO> latestApproved(int limit) {
        List<NewsComment> comments = commentMapper.selectList(
                new LambdaQueryWrapper<NewsComment>()
                        .eq(NewsComment::getAuditStatus, "approved")
                        .orderByDesc(NewsComment::getCreateTime)
                        .orderByDesc(NewsComment::getId)
                        .last("LIMIT " + Math.max(1, Math.min(limit, 20)))
        );
        return comments.stream().map(item -> {
            CommentVO vo = toVO(item);
            News news = newsMapper.selectById(item.getNewsId());
            if (news != null) vo.setNewsTitle(news.getTitle());
            return vo;
        }).toList();
    }

    public List<CommentVO> listManage(String status, Long newsId) {
        LambdaQueryWrapper<NewsComment> wrapper = new LambdaQueryWrapper<>();
        if (org.springframework.util.StringUtils.hasText(status)) wrapper.eq(NewsComment::getAuditStatus, status.trim());
        if (newsId != null) wrapper.eq(NewsComment::getNewsId, newsId);
        wrapper.orderByDesc(NewsComment::getCreateTime).orderByDesc(NewsComment::getId).last("LIMIT 200");
        return commentMapper.selectList(wrapper).stream().map(item -> {
            CommentVO vo = toVO(item);
            News news = newsMapper.selectById(item.getNewsId());
            if (news != null) vo.setNewsTitle(news.getTitle());
            return vo;
        }).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public CommentVO create(Long newsId, Long userId, CommentRequest req) {
        News news = newsMapper.selectById(newsId);
        if (news == null || !"published".equals(news.getStatus())) {
            throw new BizException(404, "新闻不存在或未发布");
        }
        String content = req.getContent().trim();
        sensitiveWordService.checkText(content);
        NewsComment parent = null;
        if (req.getParentId() != null) {
            parent = commentMapper.selectById(req.getParentId());
            if (parent == null || !newsId.equals(parent.getNewsId())) {
                throw new BizException(400, "回复的评论不存在");
            }
        }
        NewsComment comment = new NewsComment();
        comment.setNewsId(newsId);
        comment.setUserId(userId);
        comment.setParentId(req.getParentId());
        comment.setReplyToUserId(req.getReplyToUserId());
        comment.setContent(content);
        comment.setAuditStatus("pending");
        comment.setLikeCount(0);
        comment.setReplyCount(0);
        commentMapper.insert(comment);
        if (parent != null) {
            parent.setReplyCount((parent.getReplyCount() == null ? 0 : parent.getReplyCount()) + 1);
            commentMapper.updateById(parent);
            Long notifyUser = req.getReplyToUserId() != null ? req.getReplyToUserId() : parent.getUserId();
            if (notifyUser != null && !notifyUser.equals(userId)) {
                notificationService.create(notifyUser, "COMMENT_REPLY", "收到新的评论回复",
                        "有人在《" + news.getTitle() + "》下回复了你的评论。", "NEWS", newsId);
            }
        }
        pointsService.award(userId, 3, "COMMENT", req.getParentId() == null ? "发表新闻评论" : "回复新闻评论",
                "NEWS", newsId);
        return toVO(comment);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id, Long userId) {
        NewsComment comment = commentMapper.selectById(id);
        if (comment == null) throw new BizException(404, "评论不存在");
        if (!userId.equals(comment.getUserId()) && !rolePermissionService.hasPermission(userId, "comment:moderate")) {
            throw new BizException(403, "只能删除自己的评论");
        }
        if (comment.getParentId() != null) {
            NewsComment parent = commentMapper.selectById(comment.getParentId());
            if (parent != null) {
                parent.setReplyCount(Math.max(0, (parent.getReplyCount() == null ? 0 : parent.getReplyCount()) - 1));
                commentMapper.updateById(parent);
            }
        }
        commentMapper.deleteById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public CommentVO audit(Long id, String status) {
        if (!"approved".equals(status) && !"rejected".equals(status) && !"pending".equals(status)) {
            throw new BizException(400, "不支持的评论审核状态");
        }
        NewsComment comment = commentMapper.selectById(id);
        if (comment == null) throw new BizException(404, "评论不存在");
        comment.setAuditStatus(status);
        commentMapper.updateById(comment);
        return toVO(comment);
    }

    public long countApproved(Long newsId) {
        return commentMapper.selectCount(
                new LambdaQueryWrapper<NewsComment>()
                        .eq(NewsComment::getNewsId, newsId)
                        .eq(NewsComment::getAuditStatus, "approved")
        );
    }

    private List<CommentVO> toTree(List<NewsComment> comments, Long currentUserId) {
        Map<Long, CommentVO> map = new LinkedHashMap<>();
        for (NewsComment item : comments) map.put(item.getId(), toVO(item));
        if (currentUserId != null && !map.isEmpty()) {
            Set<Long> likedIds = likeMapper.selectList(
                    new LambdaQueryWrapper<UserLike>()
                            .eq(UserLike::getUserId, currentUserId)
                            .eq(UserLike::getTargetType, "COMMENT")
                            .in(UserLike::getTargetId, map.keySet())
            ).stream().map(UserLike::getTargetId).collect(Collectors.toSet());
            map.values().forEach(v -> v.setLiked(likedIds.contains(v.getId())));
        }
        List<CommentVO> roots = new ArrayList<>();
        for (CommentVO item : map.values()) {
            CommentVO parent = item.getParentId() == null ? null : map.get(item.getParentId());
            if (parent != null) parent.getChildren().add(item);
            else roots.add(item);
        }
        sortReplies(roots);
        return roots;
    }

    private void sortReplies(List<CommentVO> items) {
        items.sort(Comparator.comparing(CommentVO::getCreateTime, Comparator.nullsLast(Comparator.naturalOrder())));
        for (CommentVO item : items) sortReplies(item.getChildren());
    }

    private CommentVO toVO(NewsComment comment) {
        CommentVO vo = new CommentVO();
        vo.setId(comment.getId());
        vo.setNewsId(comment.getNewsId());
        vo.setUserId(comment.getUserId());
        vo.setParentId(comment.getParentId());
        vo.setReplyToUserId(comment.getReplyToUserId());
        vo.setContent(comment.getContent());
        vo.setAuditStatus(comment.getAuditStatus());
        vo.setLikeCount(comment.getLikeCount() == null ? 0 : comment.getLikeCount());
        vo.setReplyCount(comment.getReplyCount() == null ? 0 : comment.getReplyCount());
        vo.setCreateTime(comment.getCreateTime());
        SysUser user = comment.getUserId() == null ? null : userMapper.selectById(comment.getUserId());
        if (user != null) {
            vo.setUserName(user.getRealName() != null ? user.getRealName() : user.getUsername());
            vo.setAvatar(user.getAvatar());
        } else {
            vo.setUserName("已注销用户");
        }
        if (comment.getReplyToUserId() != null) {
            SysUser replyUser = userMapper.selectById(comment.getReplyToUserId());
            if (replyUser != null) vo.setReplyToUserName(replyUser.getRealName() != null ? replyUser.getRealName() : replyUser.getUsername());
        }
        return vo;
    }
}

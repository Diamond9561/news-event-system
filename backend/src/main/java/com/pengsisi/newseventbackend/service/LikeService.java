package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.LikeStateVO;
import com.pengsisi.newseventbackend.entity.NewsComment;
import com.pengsisi.newseventbackend.entity.UserLike;
import com.pengsisi.newseventbackend.mapper.NewsCommentMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.UserLikeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LikeService {
    private final UserLikeMapper likeMapper;
    private final NewsMapper newsMapper;
    private final NewsCommentMapper commentMapper;
    private final PointsService pointsService;

    public LikeStateVO state(Long userId, String targetType, Long targetId) {
        String type = normalizeType(targetType);
        long count = count(type, targetId);
        boolean liked = userId != null && likeMapper.selectCount(
                new LambdaQueryWrapper<UserLike>()
                        .eq(UserLike::getUserId, userId)
                        .eq(UserLike::getTargetType, type)
                        .eq(UserLike::getTargetId, targetId)
        ) > 0;
        return new LikeStateVO(liked, count);
    }

    @Transactional(rollbackFor = Exception.class)
    public LikeStateVO toggle(Long userId, String targetType, Long targetId) {
        String type = normalizeType(targetType);
        validateTarget(type, targetId);
        UserLike existing = likeMapper.selectOne(
                new LambdaQueryWrapper<UserLike>()
                        .eq(UserLike::getUserId, userId)
                        .eq(UserLike::getTargetType, type)
                        .eq(UserLike::getTargetId, targetId)
        );
        boolean liked;
        if (existing != null) {
            likeMapper.deleteById(existing.getId());
            liked = false;
        } else {
            UserLike like = new UserLike();
            like.setUserId(userId);
            like.setTargetType(type);
            like.setTargetId(targetId);
            likeMapper.insert(like);
            liked = true;
            pointsService.awardOnce(userId, 1, "LIKE", "点赞" + ("NEWS".equals(type) ? "新闻" : "评论"),
                    type, targetId);
        }
        long count = count(type, targetId);
        if ("COMMENT".equals(type)) {
            NewsComment comment = commentMapper.selectById(targetId);
            if (comment != null) {
                comment.setLikeCount((int) count);
                commentMapper.updateById(comment);
            }
        }
        return new LikeStateVO(liked, count);
    }

    public long count(String type, Long targetId) {
        return likeMapper.selectCount(
                new LambdaQueryWrapper<UserLike>()
                        .eq(UserLike::getTargetType, type)
                        .eq(UserLike::getTargetId, targetId)
        );
    }

    private void validateTarget(String type, Long targetId) {
        if ("NEWS".equals(type)) {
            if (newsMapper.selectById(targetId) == null) throw new BizException(404, "新闻不存在");
        } else {
            if (commentMapper.selectById(targetId) == null) throw new BizException(404, "评论不存在");
        }
    }

    private String normalizeType(String targetType) {
        String type = targetType == null ? "" : targetType.trim().toUpperCase();
        if (!"NEWS".equals(type) && !"COMMENT".equals(type)) {
            throw new BizException(400, "点赞对象类型只支持 NEWS 或 COMMENT");
        }
        return type;
    }
}

package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.FeedbackReplyRequest;
import com.pengsisi.newseventbackend.dto.FeedbackRequest;
import com.pengsisi.newseventbackend.entity.UserFeedback;
import com.pengsisi.newseventbackend.entity.SysUser;
import com.pengsisi.newseventbackend.mapper.SysUserMapper;
import com.pengsisi.newseventbackend.mapper.UserFeedbackMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FeedbackService {
    private final UserFeedbackMapper feedbackMapper;
    private final NotificationService notificationService;
    private final SysUserMapper sysUserMapper;

    public UserFeedback create(Long userId, FeedbackRequest req) {
        UserFeedback feedback = new UserFeedback();
        feedback.setUserId(userId);
        feedback.setFeedbackType(StringUtils.hasText(req.getFeedbackType()) ? req.getFeedbackType() : "SUGGESTION");
        feedback.setTitle(req.getTitle().trim());
        feedback.setContent(req.getContent().trim());
        feedback.setContact(req.getContact());
        feedback.setStatus("pending");
        feedbackMapper.insert(feedback);
        return feedback;
    }

    public List<UserFeedback> listMine(Long userId) {
        return feedbackMapper.selectList(
                new LambdaQueryWrapper<UserFeedback>()
                        .eq(UserFeedback::getUserId, userId)
                        .orderByDesc(UserFeedback::getCreateTime)
        ).stream().map(this::enrich).toList();
    }

    public List<UserFeedback> listAll() {
        return feedbackMapper.selectList(
                new LambdaQueryWrapper<UserFeedback>().orderByDesc(UserFeedback::getCreateTime)
        ).stream().map(this::enrich).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public UserFeedback reply(Long id, Long handlerId, FeedbackReplyRequest req) {
        UserFeedback feedback = feedbackMapper.selectById(id);
        if (feedback == null) throw new BizException(404, "反馈不存在");
        feedback.setReplyContent(req.getReplyContent().trim());
        feedback.setStatus(StringUtils.hasText(req.getStatus()) ? req.getStatus() : "replied");
        feedback.setHandledBy(handlerId);
        feedback.setReplyTime(LocalDateTime.now());
        feedbackMapper.updateById(feedback);
        notificationService.create(feedback.getUserId(), "FEEDBACK_REPLIED", "您的反馈已回复",
                "《" + feedback.getTitle() + "》处理结果：" + feedback.getReplyContent(), "FEEDBACK", feedback.getId());
        return enrich(feedback);
    }

    private UserFeedback enrich(UserFeedback feedback) {
        if (feedback.getUserId() != null) {
            SysUser user = sysUserMapper.selectById(feedback.getUserId());
            if (user != null) {
                feedback.setUserName(StringUtils.hasText(user.getRealName()) ? user.getRealName() : user.getUsername());
            }
        }
        return feedback;
    }
}

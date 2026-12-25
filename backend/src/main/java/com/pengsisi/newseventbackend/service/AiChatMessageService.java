package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.entity.AiChatMessage;
import com.pengsisi.newseventbackend.entity.AiChatSession;
import com.pengsisi.newseventbackend.mapper.AiChatMessageMapper;
import com.pengsisi.newseventbackend.mapper.AiChatSessionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AiChatMessageService {
    private final AiChatMessageMapper messageMapper;
    private final AiChatSessionMapper sessionMapper;

    public List<AiChatMessage> listBySession(Long sessionId, Long userId) {
        AiChatSession session = sessionMapper.selectById(sessionId);
        if (session == null) throw new BizException(404, "会话不存在");
        if (userId == null || !userId.equals(session.getUserId())) {
            throw new BizException(403, "无权查看该会话");
        }
        return messageMapper.selectList(
                new LambdaQueryWrapper<AiChatMessage>()
                        .eq(AiChatMessage::getSessionId, sessionId)
                        .orderByAsc(AiChatMessage::getCreateTime)
                        .orderByAsc(AiChatMessage::getId)
        );
    }

    public AiChatMessage add(Long sessionId, Long userId, String role, String content,
                             String citationsJson, String chartJson, String mode) {
        AiChatMessage message = new AiChatMessage();
        message.setSessionId(sessionId);
        message.setUserId(userId);
        message.setRole(role);
        message.setContent(content);
        message.setCitationsJson(citationsJson);
        message.setChartJson(chartJson);
        message.setFeedback(0);
        message.setMode(mode);
        messageMapper.insert(message);
        return message;
    }

    public void clear(Long sessionId, Long userId) {
        AiChatSession session = sessionMapper.selectById(sessionId);
        if (session == null) return;
        if (userId == null || !userId.equals(session.getUserId())) {
            throw new BizException(403, "无权清空该会话");
        }
        messageMapper.delete(new LambdaQueryWrapper<AiChatMessage>().eq(AiChatMessage::getSessionId, sessionId));
        session.setMessageCount(0);
        sessionMapper.updateById(session);
    }

    public AiChatMessage feedback(Long messageId, Long userId, int feedback) {
        AiChatMessage message = messageMapper.selectById(messageId);
        if (message == null) throw new BizException(404, "消息不存在");
        AiChatSession session = sessionMapper.selectById(message.getSessionId());
        if (session == null || userId == null || !userId.equals(session.getUserId())) {
            throw new BizException(403, "无权评价该消息");
        }
        message.setFeedback(feedback < 0 ? -1 : feedback > 0 ? 1 : 0);
        messageMapper.updateById(message);
        return message;
    }
}

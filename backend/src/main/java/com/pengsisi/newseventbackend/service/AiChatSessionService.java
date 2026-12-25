package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.entity.AiChatSession;
import com.pengsisi.newseventbackend.mapper.AiChatSessionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AiChatSessionService {
    private final AiChatSessionMapper sessionMapper;

    public List<AiChatSession> listByUser(Long userId) {
        if (userId == null) return List.of();
        return sessionMapper.selectList(
                new LambdaQueryWrapper<AiChatSession>()
                        .eq(AiChatSession::getUserId, userId)
                        .orderByDesc(AiChatSession::getLastMessageTime)
                        .last("LIMIT 30")
        );
    }

    public AiChatSession getOrCreate(Long userId, Long sessionId, String title) {
        if (sessionId != null) {
            AiChatSession existing = sessionMapper.selectById(sessionId);
            if (existing == null || (userId != null && !userId.equals(existing.getUserId()))) {
                throw new BizException(404, "会话不存在");
            }
            return existing;
        }
        AiChatSession session = new AiChatSession();
        session.setUserId(userId);
        session.setTitle(title == null || title.isBlank() ? "新对话" : truncate(title, 80));
        session.setMode("LOCAL_FALLBACK");
        session.setMessageCount(0);
        session.setLastMessageTime(LocalDateTime.now());
        sessionMapper.insert(session);
        return session;
    }

    public void touch(AiChatSession session, String mode, int addedMessages) {
        session.setMode(mode);
        session.setMessageCount((session.getMessageCount() == null ? 0 : session.getMessageCount()) + addedMessages);
        session.setLastMessageTime(LocalDateTime.now());
        sessionMapper.updateById(session);
    }

    public void delete(Long sessionId, Long userId) {
        AiChatSession session = sessionMapper.selectById(sessionId);
        if (session == null) return;
        if (userId == null || !userId.equals(session.getUserId())) {
            throw new BizException(403, "无权删除该会话");
        }
        sessionMapper.deleteById(sessionId);
    }

    private String truncate(String value, int max) {
        String clean = value.replaceAll("\\s+", " ").trim();
        return clean.length() <= max ? clean : clean.substring(0, max);
    }
}

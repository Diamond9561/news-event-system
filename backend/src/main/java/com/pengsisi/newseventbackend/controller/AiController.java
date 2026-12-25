package com.pengsisi.newseventbackend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.*;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.service.AiService;
import com.pengsisi.newseventbackend.service.AiTaskRecordService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {
    private final AiService aiService;
    private final AiTaskRecordService taskRecordService;
    private final SysRolePermissionService permissionService;
    private final NewsMapper newsMapper;
    private final ObjectMapper objectMapper;

    @PostMapping("/summary")
    public Result<AiSummaryResponse> summary(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        permissionService.require(request, "ai:summary");
        return Result.success(aiService.summarize(text(body, "title"), text(body, "content"),
                text(body, "summary"), (Long) request.getAttribute("currentUserId")));
    }

    @PostMapping("/key-points")
    public Result<AiKeyPointsResponse> keyPoints(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        permissionService.require(request, "ai:keypoints");
        return Result.success(aiService.extractKeyPoints(text(body, "title"), text(body, "content"),
                text(body, "keyPoints"), (Long) request.getAttribute("currentUserId")));
    }

    @PostMapping("/recommend")
    public Result<AiRecommendResponse> recommend(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        permissionService.require(request, "ai:recommend");
        return Result.success(aiService.recommendCategoryAndTags(text(body, "title"), text(body, "content"),
                (Long) request.getAttribute("currentUserId")));
    }

    @PostMapping("/review-assist")
    public Result<AiReviewAssistResponse> reviewAssist(@RequestBody Map<String, Object> body,
                                                       HttpServletRequest request) {
        permissionService.require(request, "ai:review");
        Long newsId = longValue(body.get("newsId"));
        if (newsId == null) throw new BizException(400, "newsId 不能为空");
        News news = newsMapper.selectById(newsId);
        if (news == null) throw new BizException(404, "新闻不存在");
        if (request.getAttribute("currentRoleCode") == null) throw new BizException(401, "未登录");
        return Result.success(aiService.reviewAssist(news, (Long) request.getAttribute("currentUserId")));
    }

    @PostMapping("/event-report/{eventId}")
    public Result<AiEventReportResponse> eventReport(@PathVariable Long eventId, HttpServletRequest request) {
        permissionService.require(request, "ai:report");
        return Result.success(aiService.eventReport(eventId, (Long) request.getAttribute("currentUserId")));
    }

    @PostMapping("/chat")
    public Result<AiChatResponse> chat(@Valid @RequestBody AiChatRequest req, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        if (userId != null) permissionService.require(request, "chat:use");
        return Result.success(aiService.chat(req.getQuestion(), userId, req.getSessionId()));
    }

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@Valid @RequestBody AiChatRequest req, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        if (userId != null) permissionService.require(request, "chat:use");
        AiChatResponse response = aiService.chat(req.getQuestion(), userId, req.getSessionId());
        SseEmitter emitter = new SseEmitter(30000L);
        try {
            Map<String, Object> meta = Map.of(
                    "sessionId", response.getSessionId() == null ? 0 : response.getSessionId(),
                    "messageId", response.getMessageId() == null ? 0 : response.getMessageId(),
                    "citations", response.getCitations(),
                    "chart", response.getChart(),
                    "mode", response.getMode(),
                    "model", response.getModel(),
                    "noRelevantNews", response.isNoRelevantNews(),
                    "disclaimer", response.getDisclaimer()
            );
            emitter.send(SseEmitter.event().name("meta").data(objectMapper.writeValueAsString(meta)));
            String answer = response.getAnswer();
            int chunkSize = 8;
            for (int i = 0; i < answer.length(); i += chunkSize) {
                String chunk = answer.substring(i, Math.min(answer.length(), i + chunkSize));
                emitter.send(SseEmitter.event().name("delta").data(objectMapper.writeValueAsString(Map.of("delta", chunk))));
                try {
                    Thread.sleep(12);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            emitter.send(SseEmitter.event().name("done").data("{\"done\":true}"));
            emitter.complete();
        } catch (IOException e) {
            emitter.completeWithError(e);
        }
        return emitter;
    }

    @GetMapping("/stats")
    public Result<AiStatsVO> stats(HttpServletRequest request) {
        permissionService.require(request, "ai:stats");
        return Result.success(taskRecordService.stats());
    }

    @GetMapping("/recent-citations")
    public Result<java.util.List<AiChatResponse.Citation>> recentCitations() {
        return Result.success(aiService.recentCitations(6));
    }

    private String text(Map<String, Object> body, String key) {
        Object value = body == null ? null : body.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    private Long longValue(Object value) {
        if (value instanceof Number number) return number.longValue();
        try {
            return value == null ? null : Long.parseLong(String.valueOf(value));
        } catch (Exception e) {
            return null;
        }
    }
}

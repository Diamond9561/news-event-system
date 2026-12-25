package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.entity.AiChatMessage;
import com.pengsisi.newseventbackend.service.AiChatMessageService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai/chat")
@RequiredArgsConstructor
public class AiChatMessageController {
    private final AiChatMessageService messageService;
    private final SysRolePermissionService permissionService;

    @GetMapping("/sessions/{sessionId}/messages")
    public Result<List<AiChatMessage>> list(@PathVariable Long sessionId, HttpServletRequest request) {
        permissionService.require(request, "chat:use");
        return Result.success(messageService.listBySession(sessionId, (Long) request.getAttribute("currentUserId")));
    }

    @PutMapping("/messages/{messageId}/feedback")
    public Result<AiChatMessage> feedback(@PathVariable Long messageId,
                                          @RequestBody Map<String, Object> body,
                                          HttpServletRequest request) {
        permissionService.require(request, "chat:use");
        int feedback = body.get("feedback") instanceof Number number ? number.intValue() : 0;
        return Result.success(messageService.feedback(messageId, (Long) request.getAttribute("currentUserId"), feedback));
    }
}

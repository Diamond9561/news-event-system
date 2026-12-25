package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.entity.AiChatSession;
import com.pengsisi.newseventbackend.service.AiChatMessageService;
import com.pengsisi.newseventbackend.service.AiChatSessionService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai/chat/sessions")
@RequiredArgsConstructor
public class AiChatSessionController {
    private final AiChatSessionService sessionService;
    private final AiChatMessageService messageService;
    private final SysRolePermissionService permissionService;

    @GetMapping
    public Result<List<AiChatSession>> list(HttpServletRequest request) {
        permissionService.require(request, "chat:use");
        return Result.success(sessionService.listByUser((Long) request.getAttribute("currentUserId")));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        permissionService.require(request, "chat:use");
        sessionService.delete(id, (Long) request.getAttribute("currentUserId"));
        return Result.success();
    }

    @DeleteMapping("/{id}/messages")
    public Result<Void> clear(@PathVariable Long id, HttpServletRequest request) {
        permissionService.require(request, "chat:use");
        messageService.clear(id, (Long) request.getAttribute("currentUserId"));
        return Result.success();
    }
}

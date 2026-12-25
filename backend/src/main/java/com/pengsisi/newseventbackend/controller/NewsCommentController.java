package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.CommentAuditRequest;
import com.pengsisi.newseventbackend.dto.CommentRequest;
import com.pengsisi.newseventbackend.dto.CommentVO;
import com.pengsisi.newseventbackend.service.CommentService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v14")
@RequiredArgsConstructor
public class NewsCommentController {
    private final CommentService commentService;
    private final SysRolePermissionService permissionService;

    @GetMapping("/news/{newsId}/comments")
    public Result<List<CommentVO>> list(@PathVariable Long newsId, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        String role = (String) request.getAttribute("currentRoleCode");
        if ("ADMIN".equals(role) || "REVIEWER".equals(role)) {
            return Result.success(commentService.listForModeration(newsId, userId));
        }
        return Result.success(commentService.listApproved(newsId, userId));
    }

    @PostMapping("/news/{newsId}/comments")
    public Result<CommentVO> create(@PathVariable Long newsId, @Valid @RequestBody CommentRequest req, HttpServletRequest request) {
        permissionService.require(request, "comment:create");
        return Result.success(commentService.create(newsId, (Long) request.getAttribute("currentUserId"), req));
    }

    @GetMapping("/comments/mine")
    public Result<List<CommentVO>> mine(HttpServletRequest request) {
        permissionService.require(request, "comment:read");
        return Result.success(commentService.listMine((Long) request.getAttribute("currentUserId")));
    }

    @GetMapping("/comments/manage")
    public Result<List<CommentVO>> manage(@RequestParam(required = false) String status,
                                         @RequestParam(required = false) Long newsId,
                                         HttpServletRequest request) {
        permissionService.require(request, "comment:moderate");
        return Result.success(commentService.listManage(status, newsId));
    }

    @DeleteMapping("/comments/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        permissionService.require(request, "comment:delete_own");
        commentService.delete(id, (Long) request.getAttribute("currentUserId"));
        return Result.success();
    }

    @PutMapping("/comments/{id}/audit")
    public Result<CommentVO> audit(@PathVariable Long id, @Valid @RequestBody CommentAuditRequest req,
                                   HttpServletRequest request) {
        permissionService.require(request, "comment:moderate");
        return Result.success(commentService.audit(id, req.getAuditStatus()));
    }
}

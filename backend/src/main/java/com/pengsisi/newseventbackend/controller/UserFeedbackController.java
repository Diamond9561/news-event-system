package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.FeedbackReplyRequest;
import com.pengsisi.newseventbackend.dto.FeedbackRequest;
import com.pengsisi.newseventbackend.entity.UserFeedback;
import com.pengsisi.newseventbackend.service.FeedbackService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v14/feedback")
@RequiredArgsConstructor
public class UserFeedbackController {
    private final FeedbackService feedbackService;
    private final SysRolePermissionService permissionService;

    @PostMapping
    public Result<UserFeedback> create(@Valid @RequestBody FeedbackRequest req, HttpServletRequest request) {
        permissionService.require(request, "feedback:create");
        return Result.success(feedbackService.create((Long) request.getAttribute("currentUserId"), req));
    }

    @GetMapping("/mine")
    public Result<List<UserFeedback>> mine(HttpServletRequest request) {
        permissionService.require(request, "feedback:create");
        return Result.success(feedbackService.listMine((Long) request.getAttribute("currentUserId")));
    }

    @GetMapping("/manage")
    public Result<List<UserFeedback>> manage(HttpServletRequest request) {
        permissionService.require(request, "feedback:handle");
        return Result.success(feedbackService.listAll());
    }

    @PutMapping("/{id}/reply")
    public Result<UserFeedback> reply(@PathVariable Long id, @Valid @RequestBody FeedbackReplyRequest req,
                                      HttpServletRequest request) {
        permissionService.require(request, "feedback:handle");
        return Result.success(feedbackService.reply(id, (Long) request.getAttribute("currentUserId"), req));
    }
}

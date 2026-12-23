package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.NewsVO;
import com.pengsisi.newseventbackend.dto.ReviewRecordVO;
import com.pengsisi.newseventbackend.dto.ReviewRequest;
import com.pengsisi.newseventbackend.service.ReviewService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/review")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping("/pending")
    public Result<List<NewsVO>> pendingList() {
        return Result.success(reviewService.pendingList());
    }

    @PostMapping("/{newsId}/approve")
    public Result<Void> approve(@PathVariable Long newsId, HttpServletRequest request) {
        Long reviewerId = (Long) request.getAttribute("currentUserId");
        reviewService.approve(newsId, reviewerId);
        return Result.success();
    }

    @PostMapping("/{newsId}/reject")
    public Result<Void> reject(
            @PathVariable Long newsId,
            @Valid @RequestBody ReviewRequest req,
            HttpServletRequest request
    ) {
        Long reviewerId = (Long) request.getAttribute("currentUserId");
        reviewService.reject(newsId, reviewerId, req.getComment());
        return Result.success();
    }

    @PostMapping("/{newsId}/offline")
    public Result<Void> offline(
            @PathVariable Long newsId,
            @RequestBody(required = false) ReviewRequest req,
            HttpServletRequest request
    ) {
        Long reviewerId = (Long) request.getAttribute("currentUserId");
        String comment = req != null ? req.getComment() : null;
        reviewService.offline(newsId, reviewerId, comment);
        return Result.success();
    }

    @GetMapping("/records/{newsId}")
    public Result<List<ReviewRecordVO>> records(@PathVariable Long newsId, HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute("currentUserId");
        String roleCode = (String) request.getAttribute("currentRoleCode");
        return Result.success(reviewService.records(newsId, currentUserId, roleCode));
    }
}
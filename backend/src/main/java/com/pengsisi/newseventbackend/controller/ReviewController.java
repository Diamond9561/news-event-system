package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.PageResult;
import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.NewsVO;
import com.pengsisi.newseventbackend.dto.ReviewRecordVO;
import com.pengsisi.newseventbackend.dto.ReviewRequest;
import com.pengsisi.newseventbackend.dto.ReviewStatsVO;
import com.pengsisi.newseventbackend.service.ReviewService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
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

    @GetMapping("/stats")
    public Result<ReviewStatsVO> stats(HttpServletRequest request) {
        Long reviewerId = (Long) request.getAttribute("currentUserId");
        return Result.success(reviewService.stats(reviewerId));
    }

    @GetMapping("/my-records")
    public Result<List<ReviewRecordVO>> myRecords(HttpServletRequest request) {
        Long reviewerId = (Long) request.getAttribute("currentUserId");
        return Result.success(reviewService.myRecords(reviewerId));
    }

    @GetMapping("/my-records/page")
    public Result<PageResult<ReviewRecordVO>> myRecordsPage(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            HttpServletRequest request
    ) {
        Long reviewerId = (Long) request.getAttribute("currentUserId");
        return Result.success(reviewService.myRecordsPage(reviewerId, action, startDate, endDate, pageNum, pageSize));
    }

    @GetMapping("/recheck")
    public Result<List<NewsVO>> recheck(HttpServletRequest request) {
        Long reviewerId = (Long) request.getAttribute("currentUserId");
        return Result.success(reviewService.recheckList(reviewerId));
    }

    @PostMapping("/{newsId}/approve")
    public Result<Void> approve(@PathVariable Long newsId,
                                @RequestBody(required = false) ReviewRequest req,
                                HttpServletRequest request) {
        Long reviewerId = (Long) request.getAttribute("currentUserId");
        reviewService.approve(newsId, reviewerId, req != null ? req.getComment() : null);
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

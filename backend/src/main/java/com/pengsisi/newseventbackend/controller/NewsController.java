package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.PageResult;
import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.NewsSaveRequest;
import com.pengsisi.newseventbackend.dto.NewsVO;
import com.pengsisi.newseventbackend.service.NewsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/news")
@RequiredArgsConstructor
public class NewsController {

    private final NewsService newsService;

    @GetMapping
    public Result<PageResult<NewsVO>> list(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long eventId,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long tagId,
            @RequestParam(required = false) Long sourceId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(required = false) String sort,
            HttpServletRequest request
    ) {
        String roleCode = (String) request.getAttribute("currentRoleCode");
        return Result.success(newsService.pageList(
                pageNum, pageSize, keyword, status, eventId, region, categoryId,
                tagId, sourceId, startDate, endDate, sort, roleCode
        ));
    }

    @GetMapping("/{id}")
    public Result<NewsVO> detail(@PathVariable Long id, HttpServletRequest request) {
        String roleCode = (String) request.getAttribute("currentRoleCode");
        Long userId = (Long) request.getAttribute("currentUserId");
        return Result.success(newsService.detail(id, roleCode, userId));
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody NewsSaveRequest req, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return Result.success(newsService.create(req, userId));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody NewsSaveRequest req) {
        newsService.update(id, req);
        return Result.success();
    }

    @PostMapping("/{id}/submit")
    public Result<Void> submit(@PathVariable Long id, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        newsService.submit(id, userId);
        return Result.success();
    }
}
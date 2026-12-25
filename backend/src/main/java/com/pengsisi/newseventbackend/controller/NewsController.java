package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.PageResult;
import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.NewsSaveRequest;
import com.pengsisi.newseventbackend.dto.NewsVO;
import com.pengsisi.newseventbackend.service.NewsService;
import com.pengsisi.newseventbackend.service.SearchHistoryService;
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
    private final SearchHistoryService searchHistoryService;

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
            @RequestParam(defaultValue = "false") boolean frontOnly,
            HttpServletRequest request
    ) {
        String roleCode = (String) request.getAttribute("currentRoleCode");
        Long userId = (Long) request.getAttribute("currentUserId");
        PageResult<NewsVO> result = newsService.pageList(
                pageNum, pageSize, keyword, status, eventId, region, categoryId,
                tagId, sourceId, startDate, endDate, sort, frontOnly, roleCode
        );
        if (userId != null && keyword != null && !keyword.isBlank()) {
            searchHistoryService.record(userId, keyword, result.getTotal() == null ? 0 : result.getTotal());
        }
        return Result.success(result);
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
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody NewsSaveRequest req, HttpServletRequest request) {
        newsService.update(id, req, (Long) request.getAttribute("currentUserId"));
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        newsService.delete(id, (Long) request.getAttribute("currentUserId"));
        return Result.success();
    }

    @PostMapping("/{id}/submit")
    public Result<Void> submit(@PathVariable Long id, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        newsService.submit(id, userId);
        return Result.success();
    }
}

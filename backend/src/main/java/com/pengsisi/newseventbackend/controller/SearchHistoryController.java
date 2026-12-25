package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.entity.SearchHistory;
import com.pengsisi.newseventbackend.service.SearchHistoryService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v14/search-history")
@RequiredArgsConstructor
public class SearchHistoryController {
    private final SearchHistoryService historyService;
    private final SysRolePermissionService permissionService;

    @GetMapping("/mine")
    public Result<List<SearchHistory>> mine(HttpServletRequest request) {
        permissionService.require(request, "search:history");
        return Result.success(historyService.recent((Long) request.getAttribute("currentUserId"), 12));
    }

    @GetMapping("/hot")
    public Result<List<Map<String, Object>>> hot(@RequestParam(defaultValue = "8") int limit) {
        return Result.success(historyService.hot(limit));
    }

    @PostMapping
    public Result<Void> record(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        permissionService.require(request, "search:history");
        String keyword = body.get("keyword") == null ? "" : String.valueOf(body.get("keyword"));
        long count = body.get("resultCount") instanceof Number number ? number.longValue() : 0L;
        historyService.record((Long) request.getAttribute("currentUserId"), keyword, count);
        return Result.success();
    }

    @DeleteMapping("/mine")
    public Result<Void> clear(HttpServletRequest request) {
        permissionService.require(request, "search:history");
        historyService.clear((Long) request.getAttribute("currentUserId"));
        return Result.success();
    }
}

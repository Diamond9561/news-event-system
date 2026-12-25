package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsVersion;
import com.pengsisi.newseventbackend.service.NewsVersionService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v14/news/{newsId}/versions")
@RequiredArgsConstructor
public class NewsVersionController {
    private final NewsVersionService versionService;
    private final SysRolePermissionService permissionService;

    @GetMapping
    public Result<List<NewsVersion>> list(@PathVariable Long newsId, HttpServletRequest request) {
        permissionService.require(request, "version:read");
        return Result.success(versionService.list(newsId));
    }

    @PostMapping("/{versionId}/rollback")
    public Result<News> rollback(@PathVariable Long newsId, @PathVariable Long versionId,
                                 HttpServletRequest request) {
        permissionService.require(request, "version:rollback");
        return Result.success(versionService.rollback(newsId, versionId,
                (Long) request.getAttribute("currentUserId")));
    }
}

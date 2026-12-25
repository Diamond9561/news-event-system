package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.entity.SysAnnouncement;
import com.pengsisi.newseventbackend.service.AnnouncementService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v14/announcements")
@RequiredArgsConstructor
public class SysAnnouncementController {
    private final AnnouncementService announcementService;
    private final SysRolePermissionService permissionService;

    @GetMapping
    public Result<List<SysAnnouncement>> active(@RequestParam(defaultValue = "6") int limit) {
        return Result.success(announcementService.listActive(limit));
    }

    @GetMapping("/manage")
    public Result<List<SysAnnouncement>> manage(HttpServletRequest request) {
        permissionService.require(request, "announcement:manage");
        return Result.success(announcementService.listAll());
    }

    @PostMapping
    public Result<SysAnnouncement> create(@RequestBody SysAnnouncement item, HttpServletRequest request) {
        permissionService.require(request, "announcement:manage");
        item.setId(null);
        return Result.success(announcementService.save(item, (Long) request.getAttribute("currentUserId")));
    }

    @PutMapping("/{id}")
    public Result<SysAnnouncement> update(@PathVariable Long id, @RequestBody SysAnnouncement item, HttpServletRequest request) {
        permissionService.require(request, "announcement:manage");
        item.setId(id);
        return Result.success(announcementService.save(item, (Long) request.getAttribute("currentUserId")));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        permissionService.require(request, "announcement:manage");
        announcementService.delete(id);
        return Result.success();
    }
}

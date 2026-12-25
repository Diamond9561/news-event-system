package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.EventTimelineVO;
import com.pengsisi.newseventbackend.entity.EventTimeline;
import com.pengsisi.newseventbackend.service.EventTimelineService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v14/events")
@RequiredArgsConstructor
public class EventTimelineController {
    private final EventTimelineService timelineService;
    private final SysRolePermissionService permissionService;

    @GetMapping("/{eventId}/timeline")
    public Result<List<EventTimelineVO>> list(@PathVariable Long eventId) {
        return Result.success(timelineService.listByEvent(eventId));
    }

    @PostMapping("/timeline")
    public Result<EventTimeline> create(@RequestBody EventTimeline item, HttpServletRequest request) {
        permissionService.require(request, "event:manage");
        item.setId(null);
        return Result.success(timelineService.save(item));
    }

    @PutMapping("/timeline/{id}")
    public Result<EventTimeline> update(@PathVariable Long id, @RequestBody EventTimeline item, HttpServletRequest request) {
        permissionService.require(request, "event:manage");
        item.setId(id);
        return Result.success(timelineService.save(item));
    }

    @DeleteMapping("/timeline/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        permissionService.require(request, "event:manage");
        timelineService.delete(id);
        return Result.success();
    }
}

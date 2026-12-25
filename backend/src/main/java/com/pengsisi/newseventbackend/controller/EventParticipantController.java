package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.entity.EventParticipant;
import com.pengsisi.newseventbackend.service.EventParticipantService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v14/events")
@RequiredArgsConstructor
public class EventParticipantController {
    private final EventParticipantService participantService;
    private final SysRolePermissionService permissionService;

    @GetMapping("/{eventId}/participants")
    public Result<List<EventParticipant>> list(@PathVariable Long eventId) {
        return Result.success(participantService.listByEvent(eventId));
    }

    @PostMapping("/participants")
    public Result<EventParticipant> create(@RequestBody EventParticipant item, HttpServletRequest request) {
        permissionService.require(request, "event:manage");
        item.setId(null);
        return Result.success(participantService.save(item));
    }

    @PutMapping("/participants/{id}")
    public Result<EventParticipant> update(@PathVariable Long id, @RequestBody EventParticipant item, HttpServletRequest request) {
        permissionService.require(request, "event:manage");
        item.setId(id);
        return Result.success(participantService.save(item));
    }

    @DeleteMapping("/participants/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        permissionService.require(request, "event:manage");
        participantService.delete(id);
        return Result.success();
    }
}

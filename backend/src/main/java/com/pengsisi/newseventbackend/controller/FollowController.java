package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.FollowSaveRequest;
import com.pengsisi.newseventbackend.dto.FollowStateVO;
import com.pengsisi.newseventbackend.dto.FollowUpdateRequest;
import com.pengsisi.newseventbackend.dto.FollowVO;
import com.pengsisi.newseventbackend.service.FollowService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/follows")
@RequiredArgsConstructor
public class FollowController {

    private final FollowService followService;

    @GetMapping
    public Result<List<FollowVO>> list(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return Result.success(followService.list(userId));
    }

    @GetMapping("/check")
    public Result<FollowStateVO> check(
            @RequestParam String targetType,
            @RequestParam Long targetId,
            HttpServletRequest request
    ) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return Result.success(followService.check(userId, targetType, targetId));
    }

    @PostMapping
    public Result<Long> add(
            @Valid @RequestBody FollowSaveRequest req,
            HttpServletRequest request
    ) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return Result.success(followService.add(userId, req));
    }

    @PutMapping("/{id}")
    public Result<Void> update(
            @PathVariable Long id,
            @RequestBody FollowUpdateRequest req,
            HttpServletRequest request
    ) {
        Long userId = (Long) request.getAttribute("currentUserId");
        followService.update(id, userId, req);
        return Result.success();
    }

    @PutMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable Long id, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        followService.markRead(id, userId);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> remove(@PathVariable Long id, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        followService.remove(id, userId);
        return Result.success();
    }
}

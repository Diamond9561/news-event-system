package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.AdminOverviewVO;
import com.pengsisi.newseventbackend.dto.AnalystStatsVO;
import com.pengsisi.newseventbackend.dto.LoginRecordVO;
import com.pengsisi.newseventbackend.dto.PasswordChangeRequest;
import com.pengsisi.newseventbackend.dto.ProfileUpdateRequest;
import com.pengsisi.newseventbackend.dto.ProfileVO;
import com.pengsisi.newseventbackend.dto.ViewHistoryVO;
import com.pengsisi.newseventbackend.service.ProfileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    public Result<ProfileVO> profile(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return Result.success(profileService.getProfile(userId));
    }

    @PutMapping
    public Result<Void> updateProfile(
            @Valid @RequestBody ProfileUpdateRequest req,
            HttpServletRequest request
    ) {
        Long userId = (Long) request.getAttribute("currentUserId");
        profileService.updateProfile(userId, req);
        return Result.success();
    }

    @PutMapping("/password")
    public Result<Void> changePassword(
            @Valid @RequestBody PasswordChangeRequest req,
            HttpServletRequest request
    ) {
        Long userId = (Long) request.getAttribute("currentUserId");
        profileService.changePassword(userId, req);
        return Result.success();
    }

    @GetMapping("/history")
    public Result<List<ViewHistoryVO>> history(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return Result.success(profileService.history(userId));
    }

    @DeleteMapping("/history")
    public Result<Void> clearHistory(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        profileService.clearHistory(userId);
        return Result.success();
    }

    @GetMapping("/logins")
    public Result<List<LoginRecordVO>> logins(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return Result.success(profileService.recentLogins(userId));
    }

    @GetMapping("/admin/overview")
    public Result<AdminOverviewVO> adminOverview(HttpServletRequest request) {
        requireRole(request, "ADMIN");
        Long userId = (Long) request.getAttribute("currentUserId");
        return Result.success(profileService.adminOverview(userId));
    }

    @GetMapping("/analyst/stats")
    public Result<AnalystStatsVO> analystStats(HttpServletRequest request) {
        requireRole(request, "ANALYST");
        Long userId = (Long) request.getAttribute("currentUserId");
        return Result.success(profileService.analystStats(userId));
    }

    private void requireRole(HttpServletRequest request, String expected) {
        String roleCode = (String) request.getAttribute("currentRoleCode");
        if (!expected.equals(roleCode)) {
            throw new BizException(403, "无权限访问该角色个人中心数据");
        }
    }
}

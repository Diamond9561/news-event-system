package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v14/role-permissions")
@RequiredArgsConstructor
public class SysRolePermissionController {
    private final SysRolePermissionService permissionService;

    @GetMapping("/mine")
    public Result<List<String>> mine(HttpServletRequest request) {
        return Result.success(permissionService.permissionCodesByUser((Long) request.getAttribute("currentUserId")));
    }

    @GetMapping("/{roleId}")
    public Result<List<Long>> list(@PathVariable Long roleId, HttpServletRequest request) {
        permissionService.require(request, "permission:manage");
        return Result.success(permissionService.permissionIdsByRole(roleId));
    }

    @PutMapping("/{roleId}")
    public Result<Void> assign(@PathVariable Long roleId, @RequestBody Map<String, List<Long>> body,
                               HttpServletRequest request) {
        permissionService.require(request, "permission:manage");
        permissionService.assign(roleId, body.get("permissionIds"));
        return Result.success();
    }
}

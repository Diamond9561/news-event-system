package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.entity.SysPermission;
import com.pengsisi.newseventbackend.service.SysPermissionService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v14/permissions")
@RequiredArgsConstructor
public class SysPermissionController {
    private final SysPermissionService permissionTableService;
    private final SysRolePermissionService permissionService;

    @GetMapping
    public Result<List<SysPermission>> list(@RequestParam(required = false) String module,
                                           HttpServletRequest request) {
        permissionService.require(request, "permission:manage");
        return Result.success(permissionTableService.list(module));
    }

    @PostMapping
    public Result<SysPermission> create(@RequestBody SysPermission permission, HttpServletRequest request) {
        permissionService.require(request, "permission:manage");
        permission.setId(null);
        return Result.success(permissionTableService.save(permission));
    }

    @PutMapping("/{id}")
    public Result<SysPermission> update(@PathVariable Long id, @RequestBody SysPermission permission,
                                        HttpServletRequest request) {
        permissionService.require(request, "permission:manage");
        permission.setId(id);
        return Result.success(permissionTableService.save(permission));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        permissionService.require(request, "permission:manage");
        permissionTableService.delete(id);
        return Result.success();
    }
}

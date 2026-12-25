package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.service.SysRoleMenuService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v14/role-menus")
@RequiredArgsConstructor
public class SysRoleMenuController {
    private final SysRoleMenuService roleMenuService;
    private final SysRolePermissionService permissionService;

    @GetMapping("/{roleId}")
    public Result<List<Long>> list(@PathVariable Long roleId, HttpServletRequest request) {
        permissionService.require(request, "menu:manage");
        return Result.success(roleMenuService.menuIdsByRole(roleId));
    }

    @PutMapping("/{roleId}")
    public Result<Void> assign(@PathVariable Long roleId, @RequestBody Map<String, List<Long>> body,
                               HttpServletRequest request) {
        permissionService.require(request, "menu:manage");
        roleMenuService.assign(roleId, body.get("menuIds"));
        return Result.success();
    }
}

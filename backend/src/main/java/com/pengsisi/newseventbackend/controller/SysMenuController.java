package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.MenuTreeVO;
import com.pengsisi.newseventbackend.entity.SysMenu;
import com.pengsisi.newseventbackend.service.SysMenuService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v14/menus")
@RequiredArgsConstructor
public class SysMenuController {
    private final SysMenuService menuService;
    private final SysRolePermissionService permissionService;

    @GetMapping("/my")
    public Result<List<MenuTreeVO>> my(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        if (userId == null) return Result.success(List.of());
        return Result.success(menuService.treeForUser(userId));
    }

    @GetMapping
    public Result<List<MenuTreeVO>> tree(HttpServletRequest request) {
        permissionService.require(request, "menu:manage");
        return Result.success(menuService.fullTree());
    }

    @GetMapping("/flat")
    public Result<List<SysMenu>> flat(HttpServletRequest request) {
        permissionService.require(request, "menu:manage");
        return Result.success(menuService.listAll());
    }

    @PostMapping
    public Result<SysMenu> create(@RequestBody SysMenu menu, HttpServletRequest request) {
        permissionService.require(request, "menu:manage");
        menu.setId(null);
        return Result.success(menuService.save(menu));
    }

    @PutMapping("/{id}")
    public Result<SysMenu> update(@PathVariable Long id, @RequestBody SysMenu menu, HttpServletRequest request) {
        permissionService.require(request, "menu:manage");
        menu.setId(id);
        return Result.success(menuService.save(menu));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        permissionService.require(request, "menu:manage");
        menuService.delete(id);
        return Result.success();
    }
}

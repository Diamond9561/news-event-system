package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.UserCreateRequest;
import com.pengsisi.newseventbackend.dto.UserStatusRequest;
import com.pengsisi.newseventbackend.dto.UserUpdateRequest;
import com.pengsisi.newseventbackend.dto.UserVO;
import com.pengsisi.newseventbackend.entity.SysRole;
import com.pengsisi.newseventbackend.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public Result<List<UserVO>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long roleId,
            @RequestParam(required = false) Integer status
    ) {
        return Result.success(userService.list(keyword, roleId, status));
    }

    @GetMapping("/roles")
    public Result<List<SysRole>> roles() {
        return Result.success(userService.listRoles());
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody UserCreateRequest req) {
        return Result.success(userService.create(req));
    }

    @PutMapping("/{id}")
    public Result<Void> update(
            @PathVariable Long id,
            @Valid @RequestBody UserUpdateRequest req,
            HttpServletRequest request
    ) {
        Long currentUserId = (Long) request.getAttribute("currentUserId");
        userService.update(id, req, currentUserId);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UserStatusRequest req,
            HttpServletRequest request
    ) {
        Long currentUserId = (Long) request.getAttribute("currentUserId");
        userService.updateStatus(id, req.getStatus(), currentUserId);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute("currentUserId");
        userService.delete(id, currentUserId);
        return Result.success();
    }
}

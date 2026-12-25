package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.LikeRequest;
import com.pengsisi.newseventbackend.dto.LikeStateVO;
import com.pengsisi.newseventbackend.service.LikeService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v14/likes")
@RequiredArgsConstructor
public class UserLikeController {
    private final LikeService likeService;
    private final SysRolePermissionService permissionService;

    @GetMapping
    public Result<LikeStateVO> state(@RequestParam String targetType, @RequestParam Long targetId,
                                     HttpServletRequest request) {
        return Result.success(likeService.state((Long) request.getAttribute("currentUserId"), targetType, targetId));
    }

    @PostMapping("/toggle")
    public Result<LikeStateVO> toggle(@Valid @RequestBody LikeRequest req, HttpServletRequest request) {
        permissionService.require(request, "like:toggle");
        return Result.success(likeService.toggle((Long) request.getAttribute("currentUserId"),
                req.getTargetType(), req.getTargetId()));
    }
}

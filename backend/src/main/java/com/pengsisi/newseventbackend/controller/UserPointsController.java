package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.PointsSummaryVO;
import com.pengsisi.newseventbackend.service.PointsService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v14/points")
@RequiredArgsConstructor
public class UserPointsController {
    private final PointsService pointsService;
    private final SysRolePermissionService permissionService;

    @GetMapping("/mine")
    public Result<PointsSummaryVO> mine(HttpServletRequest request) {
        permissionService.require(request, "points:read");
        return Result.success(pointsService.summary((Long) request.getAttribute("currentUserId")));
    }
}

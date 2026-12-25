package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.entity.PointsRecord;
import com.pengsisi.newseventbackend.service.PointsRecordService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v14/points-records")
@RequiredArgsConstructor
public class PointsRecordController {
    private final PointsRecordService pointsRecordService;
    private final SysRolePermissionService permissionService;

    @GetMapping("/mine")
    public Result<List<PointsRecord>> mine(HttpServletRequest request) {
        permissionService.require(request, "points:read");
        return Result.success(pointsRecordService.listByUser((Long) request.getAttribute("currentUserId"), 100));
    }
}

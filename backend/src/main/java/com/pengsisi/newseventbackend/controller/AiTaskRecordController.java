package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.AiStatsVO;
import com.pengsisi.newseventbackend.entity.AiTaskRecord;
import com.pengsisi.newseventbackend.service.AiTaskRecordService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v14/ai-task-records")
@RequiredArgsConstructor
public class AiTaskRecordController {
    private final AiTaskRecordService recordService;
    private final SysRolePermissionService permissionService;

    @GetMapping
    public Result<List<AiTaskRecord>> recent(@RequestParam(defaultValue = "30") int limit,
                                             HttpServletRequest request) {
        permissionService.require(request, "ai:stats");
        return Result.success(recordService.recent(limit));
    }

    @GetMapping("/stats")
    public Result<AiStatsVO> stats(HttpServletRequest request) {
        permissionService.require(request, "ai:stats");
        return Result.success(recordService.stats());
    }
}

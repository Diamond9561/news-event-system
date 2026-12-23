package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.AnalyticsVO;
import com.pengsisi.newseventbackend.dto.ExportRecordRequest;
import com.pengsisi.newseventbackend.service.AnalystExportService;
import com.pengsisi.newseventbackend.service.AnalyticsService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final AnalystExportService analystExportService;

    @GetMapping
    public Result<AnalyticsVO> overview() {
        return Result.success(analyticsService.overview());
    }

    @PostMapping("/export-record")
    public Result<Void> recordExport(
            @RequestBody(required = false) ExportRecordRequest req,
            HttpServletRequest request
    ) {
        Long userId = (Long) request.getAttribute("currentUserId");
        analystExportService.record(userId, req != null ? req.getFileName() : null);
        return Result.success();
    }
}

package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.ReportHandleRequest;
import com.pengsisi.newseventbackend.dto.ReportRequest;
import com.pengsisi.newseventbackend.entity.ReportRecord;
import com.pengsisi.newseventbackend.service.ReportService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v14/reports")
@RequiredArgsConstructor
public class ReportRecordController {
    private final ReportService reportService;
    private final SysRolePermissionService permissionService;

    @PostMapping
    public Result<ReportRecord> create(@Valid @RequestBody ReportRequest req, HttpServletRequest request) {
        permissionService.require(request, "report:create");
        return Result.success(reportService.create((Long) request.getAttribute("currentUserId"), req));
    }

    @GetMapping("/mine")
    public Result<List<ReportRecord>> mine(HttpServletRequest request) {
        permissionService.require(request, "report:create");
        return Result.success(reportService.listMine((Long) request.getAttribute("currentUserId")));
    }

    @GetMapping("/manage")
    public Result<List<ReportRecord>> manage(@RequestParam(required = false) String status,
                                             HttpServletRequest request) {
        permissionService.require(request, "report:handle");
        return Result.success(reportService.listAll(status));
    }

    @PutMapping("/{id}/handle")
    public Result<ReportRecord> handle(@PathVariable Long id, @Valid @RequestBody ReportHandleRequest req,
                                       HttpServletRequest request) {
        permissionService.require(request, "report:handle");
        return Result.success(reportService.handle(id, (Long) request.getAttribute("currentUserId"), req));
    }
}

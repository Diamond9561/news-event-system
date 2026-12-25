package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.entity.DataBackupRecord;
import com.pengsisi.newseventbackend.service.BackupService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v14/backups")
@RequiredArgsConstructor
public class DataBackupRecordController {
    private final BackupService backupService;
    private final SysRolePermissionService permissionService;

    @GetMapping
    public Result<List<DataBackupRecord>> list(HttpServletRequest request) {
        permissionService.require(request, "backup:manage");
        return Result.success(backupService.list());
    }

    @PostMapping("/trigger")
    public Result<DataBackupRecord> trigger(@RequestBody(required = false) Map<String, Object> body,
                                           HttpServletRequest request) {
        permissionService.require(request, "backup:manage");
        String remark = body != null && body.get("remark") != null ? String.valueOf(body.get("remark")) : "管理员手动触发";
        return Result.success(backupService.trigger((Long) request.getAttribute("currentUserId"), remark));
    }
}

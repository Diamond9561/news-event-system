package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.PageResult;
import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.OperationLogVO;
import com.pengsisi.newseventbackend.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/logs")
@RequiredArgsConstructor
public class OperationLogController {

    private final OperationLogService operationLogService;

    @GetMapping
    public Result<PageResult<OperationLogVO>> list(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean mine,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            HttpServletRequest request
    ) {
        Long operatorId = Boolean.TRUE.equals(mine)
                ? (Long) request.getAttribute("currentUserId")
                : null;
        return Result.success(operationLogService.pageList(
                pageNum, pageSize, action, keyword, operatorId, startDate, endDate));
    }
}

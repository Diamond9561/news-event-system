package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pengsisi.newseventbackend.common.PageResult;
import com.pengsisi.newseventbackend.dto.OperationLogVO;
import com.pengsisi.newseventbackend.entity.OperationLog;
import com.pengsisi.newseventbackend.entity.SysUser;
import com.pengsisi.newseventbackend.mapper.OperationLogMapper;
import com.pengsisi.newseventbackend.mapper.SysUserMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OperationLogService {

    private final OperationLogMapper operationLogMapper;
    private final SysUserMapper sysUserMapper;

    public void log(Long operatorId, String action, String targetType, Long targetId, String targetName, String detail) {
        logAndReturnId(operatorId, action, targetType, targetId, targetName, detail);
    }

    public Long logAndReturnId(Long operatorId, String action, String targetType, Long targetId, String targetName, String detail) {
        if (operatorId == null) {
            return null;
        }
        SysUser operator = sysUserMapper.selectById(operatorId);
        String operatorName = operator != null && StringUtils.hasText(operator.getUsername())
                ? operator.getUsername()
                : "未知用户";

        OperationLog log = new OperationLog();
        log.setOperatorId(operatorId);
        log.setOperatorName(operatorName);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setTargetName(targetName);
        log.setDetail(detail);
        log.setResult("成功");
        log.setIp(currentIp());
        operationLogMapper.insert(log);
        return log.getId();
    }

    public PageResult<OperationLogVO> pageList(long pageNum, long pageSize, String action, String keyword) {
        return pageList(pageNum, pageSize, action, keyword, null);
    }

    public PageResult<OperationLogVO> pageList(long pageNum, long pageSize, String action, String keyword, Long operatorId) {
        return pageList(pageNum, pageSize, action, keyword, operatorId, null, null);
    }

    public PageResult<OperationLogVO> pageList(long pageNum, long pageSize, String action, String keyword, Long operatorId,
                                               LocalDate startDate, LocalDate endDate) {
        long safePageNum = pageNum < 1 ? 1 : pageNum;
        long safePageSize = pageSize < 1 ? 10 : Math.min(pageSize, 100);

        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
        if (operatorId != null) {
            wrapper.eq(OperationLog::getOperatorId, operatorId);
        }
        if (StringUtils.hasText(action)) {
            wrapper.eq(OperationLog::getAction, action.trim());
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(OperationLog::getOperatorName, kw)
                    .or().like(OperationLog::getTargetName, kw)
                    .or().like(OperationLog::getDetail, kw)
                    .or().like(OperationLog::getAction, kw));
        }
        if (startDate != null) {
            wrapper.ge(OperationLog::getCreateTime, startDate.atStartOfDay());
        }
        if (endDate != null) {
            wrapper.lt(OperationLog::getCreateTime, endDate.plusDays(1).atStartOfDay());
        }
        wrapper.orderByDesc(OperationLog::getCreateTime).orderByDesc(OperationLog::getId);

        Page<OperationLog> page = operationLogMapper.selectPage(
                new Page<>(safePageNum, safePageSize), wrapper
        );
        List<OperationLogVO> records = page.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(records, page.getTotal(), safePageNum, safePageSize);
    }

    private OperationLogVO toVO(OperationLog log) {
        OperationLogVO vo = new OperationLogVO();
        vo.setId(log.getId());
        vo.setOperatorId(log.getOperatorId());
        vo.setOperatorName(log.getOperatorName());
        vo.setAction(log.getAction());
        vo.setTargetType(log.getTargetType());
        vo.setTargetId(log.getTargetId());
        vo.setTargetName(log.getTargetName());
        vo.setDetail(log.getDetail());
        vo.setResult(log.getResult());
        vo.setIp(log.getIp());
        vo.setCreateTime(log.getCreateTime());
        return vo;
    }

    private String currentIp() {
        try {
            var attributes = RequestContextHolder.getRequestAttributes();
            if (attributes instanceof ServletRequestAttributes servletAttributes) {
                HttpServletRequest request = servletAttributes.getRequest();
                String forwarded = request.getHeader("X-Forwarded-For");
                if (StringUtils.hasText(forwarded)) {
                    return forwarded.split(",")[0].trim();
                }
                return request.getRemoteAddr();
            }
        } catch (Exception ignored) {
            // 非请求线程中记录日志时忽略IP
        }
        return null;
    }
}

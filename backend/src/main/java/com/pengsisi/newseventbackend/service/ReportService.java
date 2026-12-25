package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.ReportHandleRequest;
import com.pengsisi.newseventbackend.dto.ReportRequest;
import com.pengsisi.newseventbackend.entity.NewsComment;
import com.pengsisi.newseventbackend.entity.ReportRecord;
import com.pengsisi.newseventbackend.mapper.NewsCommentMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.ReportRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportService {
    private final ReportRecordMapper reportMapper;
    private final NewsMapper newsMapper;
    private final NewsCommentMapper commentMapper;
    private final NotificationService notificationService;

    public ReportRecord create(Long reporterId, ReportRequest req) {
        String type = req.getTargetType().trim().toUpperCase();
        if (!"NEWS".equals(type) && !"COMMENT".equals(type)) {
            throw new BizException(400, "举报对象类型只支持 NEWS 或 COMMENT");
        }
        if ("NEWS".equals(type) && newsMapper.selectById(req.getTargetId()) == null) {
            throw new BizException(404, "被举报新闻不存在");
        }
        if ("COMMENT".equals(type) && commentMapper.selectById(req.getTargetId()) == null) {
            throw new BizException(404, "被举报评论不存在");
        }
        ReportRecord record = new ReportRecord();
        record.setReporterId(reporterId);
        record.setTargetType(type);
        record.setTargetId(req.getTargetId());
        record.setReasonType(StringUtils.hasText(req.getReasonType()) ? req.getReasonType().trim() : "OTHER");
        record.setDescription(req.getDescription());
        record.setStatus("pending");
        reportMapper.insert(record);
        return record;
    }

    public List<ReportRecord> listMine(Long userId) {
        return reportMapper.selectList(
                new LambdaQueryWrapper<ReportRecord>()
                        .eq(ReportRecord::getReporterId, userId)
                        .orderByDesc(ReportRecord::getCreateTime)
        );
    }

    public List<ReportRecord> listAll(String status) {
        LambdaQueryWrapper<ReportRecord> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) wrapper.eq(ReportRecord::getStatus, status.trim());
        wrapper.orderByDesc(ReportRecord::getCreateTime);
        return reportMapper.selectList(wrapper);
    }

    @Transactional(rollbackFor = Exception.class)
    public ReportRecord handle(Long id, Long handlerId, ReportHandleRequest req) {
        ReportRecord record = reportMapper.selectById(id);
        if (record == null) throw new BizException(404, "举报记录不存在");
        String status = StringUtils.hasText(req.getStatus()) ? req.getStatus().trim() : "resolved";
        record.setStatus(status);
        record.setHandleResult(req.getHandleResult().trim());
        record.setHandlerId(handlerId);
        record.setHandleTime(LocalDateTime.now());
        reportMapper.updateById(record);
        notificationService.create(record.getReporterId(), "REPORT_HANDLED", "举报处理结果通知",
                "您提交的举报已有处理结果：" + record.getHandleResult(), "REPORT", record.getId());
        if ("resolved".equals(status) && "COMMENT".equals(record.getTargetType())) {
            NewsComment comment = commentMapper.selectById(record.getTargetId());
            if (comment != null) {
                comment.setAuditStatus("rejected");
                commentMapper.updateById(comment);
            }
        }
        return record;
    }
}

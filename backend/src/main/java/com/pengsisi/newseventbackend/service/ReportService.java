package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.ReportHandleRequest;
import com.pengsisi.newseventbackend.dto.ReportRequest;
import com.pengsisi.newseventbackend.entity.NewsComment;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.ReportRecord;
import com.pengsisi.newseventbackend.entity.SysUser;
import com.pengsisi.newseventbackend.mapper.NewsCommentMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.ReportRecordMapper;
import com.pengsisi.newseventbackend.mapper.SysUserMapper;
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
    private final SysUserMapper sysUserMapper;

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
        return enrich(record);
    }

    public List<ReportRecord> listMine(Long userId) {
        return reportMapper.selectList(
                new LambdaQueryWrapper<ReportRecord>()
                        .eq(ReportRecord::getReporterId, userId)
                        .orderByDesc(ReportRecord::getCreateTime)
        ).stream().map(this::enrich).toList();
    }

    public List<ReportRecord> listAll(String status) {
        LambdaQueryWrapper<ReportRecord> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) wrapper.eq(ReportRecord::getStatus, status.trim());
        wrapper.orderByDesc(ReportRecord::getCreateTime);
        return reportMapper.selectList(wrapper).stream().map(this::enrich).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public ReportRecord handle(Long id, Long handlerId, ReportHandleRequest req) {
        ReportRecord record = reportMapper.selectById(id);
        if (record == null) throw new BizException(404, "举报记录不存在");
        String action = StringUtils.hasText(req.getAction()) ? req.getAction().trim().toUpperCase() : "RESOLVE";
        String status = switch (action) {
            case "DELETE_CONTENT", "WARN_USER" -> "resolved";
            case "REJECT_REPORT" -> "rejected";
            default -> StringUtils.hasText(req.getStatus()) ? req.getStatus().trim() : "resolved";
        };
        String result = req.getHandleResult().trim();
        record.setStatus(status);
        record.setHandleResult(result);
        record.setHandlerId(handlerId);
        record.setHandleTime(LocalDateTime.now());
        reportMapper.updateById(record);
        notificationService.create(record.getReporterId(), "REPORT_HANDLED", "举报处理结果通知",
                "您提交的举报已有处理结果：" + result, "REPORT", record.getId());
        Long targetAuthorId = null;
        if ("DELETE_CONTENT".equals(action)) {
            if ("COMMENT".equals(record.getTargetType())) {
                NewsComment comment = commentMapper.selectById(record.getTargetId());
                if (comment != null) {
                    comment.setAuditStatus("rejected");
                    commentMapper.updateById(comment);
                    targetAuthorId = comment.getUserId();
                }
            } else if ("NEWS".equals(record.getTargetType())) {
                News news = newsMapper.selectById(record.getTargetId());
                if (news != null) {
                    news.setStatus("offline");
                    newsMapper.updateById(news);
                    targetAuthorId = news.getCreateBy();
                }
            }
        } else if ("WARN_USER".equals(action)) {
            targetAuthorId = resolveTargetAuthorId(record);
        }
        if (targetAuthorId != null) {
            notificationService.create(targetAuthorId, "CONTENT_WARNING", "内容管理提醒",
                    "您发布的内容经核查存在需要整改的问题，请及时检查。处理说明：" + result,
                    "REPORT", record.getId());
        }
        return enrich(record);
    }

    private Long resolveTargetAuthorId(ReportRecord record) {
        if ("COMMENT".equals(record.getTargetType())) {
            NewsComment comment = commentMapper.selectById(record.getTargetId());
            return comment != null ? comment.getUserId() : null;
        }
        News news = newsMapper.selectById(record.getTargetId());
        return news != null ? news.getCreateBy() : null;
    }

    private ReportRecord enrich(ReportRecord record) {
        SysUser reporter = sysUserMapper.selectById(record.getReporterId());
        if (reporter != null) {
            record.setReporterName(StringUtils.hasText(reporter.getRealName()) ? reporter.getRealName() : reporter.getUsername());
        }
        if ("NEWS".equals(record.getTargetType())) {
            News news = newsMapper.selectById(record.getTargetId());
            if (news != null) {
                record.setTargetTitle(news.getTitle());
                record.setTargetContent(StringUtils.hasText(news.getSummary()) ? news.getSummary() : news.getContent());
                SysUser author = news.getCreateBy() == null ? null : sysUserMapper.selectById(news.getCreateBy());
                if (author != null) record.setTargetAuthor(StringUtils.hasText(author.getRealName()) ? author.getRealName() : author.getUsername());
            }
        } else if ("COMMENT".equals(record.getTargetType())) {
            NewsComment comment = commentMapper.selectById(record.getTargetId());
            if (comment != null) {
                News news = newsMapper.selectById(comment.getNewsId());
                record.setTargetTitle(news != null ? "《" + news.getTitle() + "》下的评论" : "新闻评论");
                record.setTargetContent(comment.getContent());
                SysUser author = sysUserMapper.selectById(comment.getUserId());
                if (author != null) record.setTargetAuthor(StringUtils.hasText(author.getRealName()) ? author.getRealName() : author.getUsername());
            }
        }
        if (record.getHandlerId() != null) {
            SysUser handler = sysUserMapper.selectById(record.getHandlerId());
            if (handler != null) record.setHandlerName(StringUtils.hasText(handler.getRealName()) ? handler.getRealName() : handler.getUsername());
        }
        return record;
    }
}

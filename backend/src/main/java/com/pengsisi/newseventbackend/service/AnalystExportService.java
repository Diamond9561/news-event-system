package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.entity.AnalystExportRecord;
import com.pengsisi.newseventbackend.mapper.AnalystExportRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AnalystExportService {

    private final AnalystExportRecordMapper analystExportRecordMapper;

    @Transactional(rollbackFor = Exception.class)
    public void record(Long userId, String fileName) {
        if (userId == null) {
            return;
        }
        AnalystExportRecord record = new AnalystExportRecord();
        record.setUserId(userId);
        record.setFileName(StringUtils.hasText(fileName) ? fileName.trim() : "研判简报.csv");
        analystExportRecordMapper.insert(record);
    }

    public Long count(Long userId) {
        if (userId == null) {
            return 0L;
        }
        return analystExportRecordMapper.selectCount(
                new LambdaQueryWrapper<AnalystExportRecord>().eq(AnalystExportRecord::getUserId, userId)
        );
    }

    public List<AnalystExportRecord> recent(Long userId) {
        if (userId == null) {
            return List.of();
        }
        return analystExportRecordMapper.selectList(
                new LambdaQueryWrapper<AnalystExportRecord>()
                        .eq(AnalystExportRecord::getUserId, userId)
                        .orderByDesc(AnalystExportRecord::getCreateTime)
                        .orderByDesc(AnalystExportRecord::getId)
                        .last("LIMIT 10")
        );
    }
}

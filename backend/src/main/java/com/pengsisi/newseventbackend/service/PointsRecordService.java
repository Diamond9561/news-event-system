package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.entity.PointsRecord;
import com.pengsisi.newseventbackend.mapper.PointsRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PointsRecordService {

    private final PointsRecordMapper pointsRecordMapper;

    public List<PointsRecord> listByUser(Long userId, int limit) {
        if (userId == null) {
            return List.of();
        }
        int safeLimit = Math.max(1, Math.min(limit, 100));
        return pointsRecordMapper.selectList(
                new LambdaQueryWrapper<PointsRecord>()
                        .eq(PointsRecord::getUserId, userId)
                        .orderByDesc(PointsRecord::getCreateTime)
                        .orderByDesc(PointsRecord::getId)
                        .last("LIMIT " + safeLimit)
        );
    }

    public void insert(PointsRecord record) {
        pointsRecordMapper.insert(record);
    }

    public boolean hasLoginRecordToday(Long userId) {
        LocalDateTime start = LocalDate.now().atStartOfDay();
        return pointsRecordMapper.selectCount(
                new LambdaQueryWrapper<PointsRecord>()
                        .eq(PointsRecord::getUserId, userId)
                        .eq(PointsRecord::getReasonType, "LOGIN")
                        .ge(PointsRecord::getCreateTime, start)
        ) > 0;
    }

    public boolean hasReasonForTarget(Long userId, String reasonType, String bizType, Long bizId) {
        if (userId == null || bizId == null) {
            return false;
        }
        return pointsRecordMapper.selectCount(
                new LambdaQueryWrapper<PointsRecord>()
                        .eq(PointsRecord::getUserId, userId)
                        .eq(PointsRecord::getReasonType, reasonType)
                        .eq(PointsRecord::getBizType, bizType)
                        .eq(PointsRecord::getBizId, bizId)
                        .gt(PointsRecord::getChangePoints, 0)
        ) > 0;
    }
}

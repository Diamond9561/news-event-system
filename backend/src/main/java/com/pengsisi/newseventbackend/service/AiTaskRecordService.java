package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.dto.AiStatsVO;
import com.pengsisi.newseventbackend.entity.AiTaskRecord;
import com.pengsisi.newseventbackend.mapper.AiTaskRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AiTaskRecordService {
    private final AiTaskRecordMapper taskRecordMapper;

    public AiTaskRecord record(Long userId, String taskType, String provider, String model, String mode,
                               boolean success, long durationMs, int promptTokens, int completionTokens,
                               String requestSummary, String responseSummary, String errorMessage) {
        AiTaskRecord record = new AiTaskRecord();
        record.setUserId(userId);
        record.setTaskType(taskType);
        record.setProvider(provider);
        record.setModel(model);
        record.setMode(mode);
        record.setSuccess(success ? 1 : 0);
        record.setDurationMs(durationMs);
        record.setPromptTokens(promptTokens);
        record.setCompletionTokens(completionTokens);
        record.setRequestSummary(limit(requestSummary, 1000));
        record.setResponseSummary(limit(responseSummary, 1000));
        record.setErrorMessage(limit(errorMessage, 1000));
        taskRecordMapper.insert(record);
        return record;
    }

    public List<AiTaskRecord> recent(int limit) {
        return taskRecordMapper.selectList(
                new LambdaQueryWrapper<AiTaskRecord>()
                        .orderByDesc(AiTaskRecord::getCreateTime)
                        .orderByDesc(AiTaskRecord::getId)
                        .last("LIMIT " + Math.max(1, Math.min(limit, 200)))
        );
    }

    public AiStatsVO stats() {
        List<AiTaskRecord> all = taskRecordMapper.selectList(null);
        AiStatsVO vo = new AiStatsVO();
        long total = all.size();
        long success = all.stream().filter(r -> r.getSuccess() != null && r.getSuccess() == 1).count();
        vo.setTotalCount(total);
        vo.setSuccessCount(success);
        vo.setSuccessRate(percent(success, total));
        vo.setAverageDurationMs(total == 0 ? 0 : Math.round(all.stream()
                .mapToLong(r -> r.getDurationMs() == null ? 0 : r.getDurationMs()).average().orElse(0)));
        vo.setModelCallCount(all.stream().filter(r -> "MODEL".equals(r.getMode())).count());
        vo.setLocalFallbackCount(all.stream().filter(r -> "LOCAL_FALLBACK".equals(r.getMode())).count());

        Map<String, List<AiTaskRecord>> grouped = all.stream()
                .collect(Collectors.groupingBy(AiTaskRecord::getTaskType, LinkedHashMap::new, Collectors.toList()));
        List<AiStatsVO.TypeStat> types = new ArrayList<>();
        for (Map.Entry<String, List<AiTaskRecord>> entry : grouped.entrySet()) {
            long count = entry.getValue().size();
            long typeSuccess = entry.getValue().stream()
                    .filter(r -> r.getSuccess() != null && r.getSuccess() == 1).count();
            AiStatsVO.TypeStat stat = new AiStatsVO.TypeStat();
            stat.setTaskType(entry.getKey());
            stat.setCount(count);
            stat.setPercentage(percent(count, total));
            stat.setSuccessRate(percent(typeSuccess, count));
            stat.setAverageDurationMs(count == 0 ? 0 : Math.round(entry.getValue().stream()
                    .mapToLong(r -> r.getDurationMs() == null ? 0 : r.getDurationMs()).average().orElse(0)));
            types.add(stat);
        }
        types.sort((a, b) -> Long.compare(b.getCount(), a.getCount()));
        vo.setByType(types);
        vo.setRecentRecords(recent(30));
        return vo;
    }

    private double percent(long part, long total) {
        if (total <= 0) return 0.0;
        return Math.round(part * 10000.0 / total) / 100.0;
    }

    private String limit(String value, int length) {
        if (value == null) return null;
        return value.length() <= length ? value : value.substring(0, length);
    }
}

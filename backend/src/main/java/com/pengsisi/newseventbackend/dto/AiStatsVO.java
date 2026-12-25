package com.pengsisi.newseventbackend.dto;

import com.pengsisi.newseventbackend.entity.AiTaskRecord;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AiStatsVO {
    private Long totalCount;
    private Long successCount;
    private Double successRate;
    private Long averageDurationMs;
    private Long modelCallCount;
    private Long localFallbackCount;
    private List<TypeStat> byType = new ArrayList<>();
    private List<AiTaskRecord> recentRecords = new ArrayList<>();

    @Data
    public static class TypeStat {
        private String taskType;
        private Long count;
        private Double percentage;
        private Double successRate;
        private Long averageDurationMs;
    }
}

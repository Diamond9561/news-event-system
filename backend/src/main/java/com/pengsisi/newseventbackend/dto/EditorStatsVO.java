package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.List;

@Data
public class EditorStatsVO {

    private Long draftCount;
    private Long pendingCount;
    private Long rejectedCount;
    private Long publishedCount;
    private Long offlineCount;
    private Double approvalRate;
    private Long reviewRejectCount;
    private List<NewsTrendVO> trend;
}

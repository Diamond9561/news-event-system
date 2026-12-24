package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.List;

@Data
public class EditorStatsVO {

    private Long draftCount;
    private Long pendingCount;
    private Long rejectedCount;
    private Long publishedCount;
    private Long totalPublishedCount;
    private Long monthPublishedCount;
    private Long offlineCount;
    private Long importedTotalCount;
    private Double approvalRate;
    private Long reviewRejectCount;
    private List<StatCountVO> categoryDistribution;
    private List<NewsTrendVO> trend;
    private List<NewsTrendVO> trend30;
}

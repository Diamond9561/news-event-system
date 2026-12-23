package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.List;

@Data
public class AnalyticsVO {

    private Long newsTotal;
    private Long eventTotal;
    private Long pendingCount;
    private List<StatCountVO> regionStats;
    private List<StatCountVO> categoryStats;
    private List<StatCountVO> eventTypeStats;
    private List<NewsTrendVO> publishTrend;
    private List<StatCountVO> sourceTrustStats;
    private List<StatCountVO> eventFocusStats;
    private Double reviewApprovalRate;
    private Long reviewApproveCount;
    private Long reviewRejectCount;
    private List<TagHeatVO> tagHeatTop;
}

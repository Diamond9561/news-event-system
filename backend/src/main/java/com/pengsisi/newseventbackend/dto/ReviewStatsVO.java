package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.List;

@Data
public class ReviewStatsVO {

    private Long pendingCount;
    private Long publishedCount;
    private Long myApproveCount;
    private Long myRejectCount;
    private Long myOfflineCount;
    private Long myTotalCount;
    private Long recheckCount;
    private List<NewsTrendVO> trend;
}

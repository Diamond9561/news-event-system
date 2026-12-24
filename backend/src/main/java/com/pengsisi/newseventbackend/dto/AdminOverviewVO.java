package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.List;

@Data
public class AdminOverviewVO {

    private Long userCount;
    private Long newsCount;
    private Long publishedCount;
    private Long eventCount;
    private Long sourceCount;
    private Long categoryCount;
    private Long logCount;
    private Long pendingCount;
    private Long unreadNotificationCount;
    private Long activeUserCount7;
    private Long activeUserCount30;
    private List<StatCountVO> roleDistribution;
    private List<StatCountVO> newsStatusDistribution;
    private List<NewsTrendVO> newsTrend7;
    private List<NewsTrendVO> newsTrend30;
}

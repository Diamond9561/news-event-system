package com.pengsisi.newseventbackend.dto;

import lombok.Data;

@Data
public class AdminOverviewVO {

    private Long userCount;
    private Long newsCount;
    private Long eventCount;
    private Long categoryCount;
    private Long logCount;
    private Long pendingCount;
    private Long unreadNotificationCount;
}

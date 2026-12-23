package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.List;

@Data
public class NotificationListVO {

    private Long unreadCount;
    private List<NotificationVO> list;
}

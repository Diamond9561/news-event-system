package com.pengsisi.newseventbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("event")
public class Event {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String eventName;

    private String eventType;

    private String region;

    private String description;

    private String latestProgress;

    private String coverImage;

    private String imageCaption;

    private String imageCredit;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private String focusLevel;

    private String status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
package com.pengsisi.newseventbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("event_timeline")
public class EventTimeline {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long eventId;
    private String title;
    private String description;
    private LocalDateTime eventTime;
    private String nodeType;
    private Long relatedNewsId;
    private Integer sortOrder;
    private LocalDateTime createTime;
}

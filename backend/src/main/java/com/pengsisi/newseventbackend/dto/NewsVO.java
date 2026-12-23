package com.pengsisi.newseventbackend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pengsisi.newseventbackend.entity.Tag;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class NewsVO {

    private Long id;
    private String title;
    private String summary;
    private String keyPoints;
    private Long sourceId;
    private String sourceName;
    private String sourceUrl;
    private Long eventId;
    private String eventName;
    private String region;
    private String status;
    private Long reviewerId;
    private Long createBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime publishTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    private List<Tag> tags;
}
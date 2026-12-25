package com.pengsisi.newseventbackend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pengsisi.newseventbackend.entity.EventParticipant;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class EventDetailVO {

    private Long id;
    private String eventName;
    private String eventType;
    private String region;
    private String description;
    private String latestProgress;
    private String coverImage;
    private String imageCaption;
    private String imageCredit;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;

    private String focusLevel;
    private String status;

    private Long publishedNewsCount;
    private Long sourceCount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime latestUpdateTime;

    private Long durationDays;
    private List<SourceStatVO> sourceStats;
    private List<EventBriefVO> relatedEvents;
    private List<NewsVO> newsList;
    private List<EventTimelineVO> timeline;
    private List<EventParticipant> participants;
}

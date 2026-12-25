package com.pengsisi.newseventbackend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class EventTimelineVO {
    private Long id;
    private Long eventId;
    private String title;
    private String description;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime eventTime;
    private String nodeType;
    private Long relatedNewsId;
    private String relatedNewsTitle;
    private Integer sortOrder;
}

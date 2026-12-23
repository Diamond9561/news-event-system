package com.pengsisi.newseventbackend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FavoriteEventVO {

    private Long id;
    private String eventName;
    private String eventType;
    private String region;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    private String focusLevel;
    private String status;
    private String latestProgress;
    private String coverImage;
    private NewsBriefVO latestNews;
}

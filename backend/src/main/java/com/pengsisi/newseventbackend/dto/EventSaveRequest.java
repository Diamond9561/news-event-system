package com.pengsisi.newseventbackend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class EventSaveRequest {

    @NotBlank(message = "事件名称不能为空")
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
}
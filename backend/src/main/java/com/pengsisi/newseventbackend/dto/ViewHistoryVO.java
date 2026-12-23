package com.pengsisi.newseventbackend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ViewHistoryVO {

    private String targetType;
    private Long targetId;
    private String title;
    private String summary;
    private String coverImage;
    private String subtitle;
    private String route;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime viewTime;
}

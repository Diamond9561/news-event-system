package com.pengsisi.newseventbackend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ReviewRecordVO {

    private Long id;
    private Long newsId;
    private String newsTitle;
    private String categoryName;
    private Long reviewerId;
    private String reviewerName;
    private String action;
    private String comment;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
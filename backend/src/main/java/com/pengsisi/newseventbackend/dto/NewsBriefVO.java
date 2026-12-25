package com.pengsisi.newseventbackend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NewsBriefVO {

    private Long id;
    private String title;
    private String summary;
    private String categoryName;
    private String coverImage;
    private String sourceName;
    private String sourceUrl;
    private Integer viewCount;
    private Long likeCount;
    private Long commentCount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime publishTime;
}

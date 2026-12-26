package com.pengsisi.newseventbackend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class NewsSaveRequest {

    @NotBlank(message = "标题不能为空")
    private String title;

    private String summary;

    private String keyPoints;

    private String content;

    private String coverImage;

    private String contentImage;

    private String contentImageCaption;

    private String contentImageCredit;

    private String imageCaption;

    private String imageCredit;

    @NotNull(message = "分类不能为空")
    private Long categoryId;

    @NotNull(message = "信源不能为空")
    private Long sourceId;

    @NotBlank(message = "原文链接不能为空")
    private String sourceUrl;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime publishTime;

    private Long eventId;

    private String region;

    private List<Long> tagIds;
}

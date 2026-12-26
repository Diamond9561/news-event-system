package com.pengsisi.newseventbackend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pengsisi.newseventbackend.entity.Tag;
import com.pengsisi.newseventbackend.entity.NewsAttachment;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class NewsVO {

    private Long id;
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
    private Long sourceId;
    private String sourceName;
    private String sourceUrl;
    private Long eventId;
    private String eventName;
    private Long categoryId;
    private String categoryName;
    private String region;
    private String status;
    private Long reviewerId;
    private Long createBy;
    private Integer viewCount;
    private Long likeCount;
    private Long commentCount;
    private Boolean liked;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime submitTime;

    private String submitterName;
    private Double waitingHours;
    private String priority;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime publishTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    private List<Tag> tags;
    private List<NewsBriefVO> relatedNews;
    private List<NewsAttachment> attachments;
}

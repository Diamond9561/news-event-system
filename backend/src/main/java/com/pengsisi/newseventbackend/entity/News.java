package com.pengsisi.newseventbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("news")
public class News {

    @TableId(type = IdType.AUTO)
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

    private String sourceUrl;

    private LocalDateTime publishTime;

    private Long eventId;

    private Long categoryId;

    private String region;

    private String status;

    private Long reviewerId;

    private LocalDateTime submitTime;

    private Long createBy;

    private Integer viewCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}

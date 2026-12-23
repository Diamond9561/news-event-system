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

    private Long sourceId;

    private String sourceUrl;

    private LocalDateTime publishTime;

    private Long eventId;

    private String region;

    private String status;

    private Long reviewerId;

    private Long createBy;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
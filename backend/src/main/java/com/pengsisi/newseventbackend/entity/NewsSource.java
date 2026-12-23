package com.pengsisi.newseventbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("news_source")
public class NewsSource {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String sourceName;

    private String sourceType;

    private String homepage;

    private String trustLevel;

    private Integer status;

    private LocalDateTime createTime;
}
package com.pengsisi.newseventbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("carousel_banner")
public class CarouselBanner {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long newsId;
    private String title;
    private String subtitle;
    private String imageUrl;
    private String sourceName;
    private Integer sortOrder;
    private Integer status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Long createBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

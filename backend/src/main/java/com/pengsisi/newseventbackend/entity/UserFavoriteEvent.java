package com.pengsisi.newseventbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_favorite_event")
public class UserFavoriteEvent {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long eventId;

    private LocalDateTime createTime;
}
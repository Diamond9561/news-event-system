package com.pengsisi.newseventbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_login_record")
public class SysLoginRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String username;

    private LocalDateTime loginTime;

    private String ip;

    private String userAgent;

    private String result;
}

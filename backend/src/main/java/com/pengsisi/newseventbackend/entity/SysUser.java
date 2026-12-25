package com.pengsisi.newseventbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class SysUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    private String realName;

    private String avatar;

    private String department;

    private String contact;

    private String bio;

    private LocalDateTime passwordUpdateTime;

    private String passwordStrength;

    private Long roleId;

    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}

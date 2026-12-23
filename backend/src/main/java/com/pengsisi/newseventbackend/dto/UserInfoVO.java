package com.pengsisi.newseventbackend.dto;

import lombok.Data;

@Data
public class UserInfoVO {

    private Long id;
    private String username;
    private String realName;
    private String roleCode;
}
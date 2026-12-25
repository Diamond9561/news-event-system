package com.pengsisi.newseventbackend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ProfileVO {

    private Long id;
    private String username;
    private String realName;
    private String roleCode;
    private String avatar;
    private String department;
    private String contact;
    private String bio;
    private Integer accountStatus;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastLoginTime;

    private String lastLoginIp;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime passwordUpdateTime;

    private String passwordStrength;
    private String securityLevel;
    private Integer securityScore;
    private List<String> securityBasis;

    private List<FavoriteEventVO> favorites;
    private List<NewsBriefVO> recommendedNews;
}

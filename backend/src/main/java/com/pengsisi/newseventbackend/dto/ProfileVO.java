package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.List;

@Data
public class ProfileVO {

    private Long id;
    private String username;
    private String realName;
    private String roleCode;
    private List<FavoriteEventVO> favorites;
    private List<NewsBriefVO> recommendedNews;
}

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

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    private List<FavoriteEventVO> favorites;
    private List<NewsBriefVO> recommendedNews;
}

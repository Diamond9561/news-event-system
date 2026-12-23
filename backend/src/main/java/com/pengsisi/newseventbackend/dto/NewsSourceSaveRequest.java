package com.pengsisi.newseventbackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class NewsSourceSaveRequest {

    @NotBlank(message = "信源名称不能为空")
    private String sourceName;

    private String sourceType;

    private String homepage;

    private String trustLevel;

    private Integer status;
}
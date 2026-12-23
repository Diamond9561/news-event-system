package com.pengsisi.newseventbackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TagSaveRequest {

    @NotBlank(message = "标签名称不能为空")
    private String tagName;

    private String tagType;

    private Integer status;
}
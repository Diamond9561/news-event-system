package com.pengsisi.newseventbackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LikeRequest {
    @NotBlank(message = "点赞对象类型不能为空")
    private String targetType;
    @NotNull(message = "点赞对象不能为空")
    private Long targetId;
}

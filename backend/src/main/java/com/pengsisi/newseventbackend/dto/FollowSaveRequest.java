package com.pengsisi.newseventbackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class FollowSaveRequest {

    @NotBlank(message = "关注对象类型不能为空")
    private String targetType;

    @NotNull(message = "关注对象ID不能为空")
    private Long targetId;

    private Boolean special;
}

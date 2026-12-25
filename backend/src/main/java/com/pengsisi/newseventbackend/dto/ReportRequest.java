package com.pengsisi.newseventbackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReportRequest {
    @NotBlank(message = "举报对象类型不能为空")
    private String targetType;
    @NotNull(message = "举报对象不能为空")
    private Long targetId;
    private String reasonType;
    private String description;
}

package com.pengsisi.newseventbackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReportHandleRequest {
    private String action;
    @NotBlank(message = "处理状态不能为空")
    private String status;
    @NotBlank(message = "处理结果不能为空")
    private String handleResult;
}

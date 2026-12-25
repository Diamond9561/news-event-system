package com.pengsisi.newseventbackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class FeedbackRequest {
    private String feedbackType;
    @NotBlank(message = "反馈标题不能为空")
    @Size(max = 255, message = "标题过长")
    private String title;
    @NotBlank(message = "反馈内容不能为空")
    @Size(max = 2000, message = "反馈内容过长")
    private String content;
    private String contact;
}

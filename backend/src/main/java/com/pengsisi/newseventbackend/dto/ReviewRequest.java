package com.pengsisi.newseventbackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReviewRequest {

    @NotBlank(message = "审核意见不能为空")
    private String comment;
}
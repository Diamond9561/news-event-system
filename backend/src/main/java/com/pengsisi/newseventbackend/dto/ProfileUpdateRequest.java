package com.pengsisi.newseventbackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProfileUpdateRequest {

    @NotBlank(message = "昵称不能为空")
    @Size(max = 64, message = "昵称不能超过64个字符")
    private String realName;

    @Size(max = 255, message = "头像地址不能超过255个字符")
    private String avatar;

    @Size(max = 128, message = "所属部门/方向不能超过128个字符")
    private String department;

    @Size(max = 128, message = "联系方式不能超过128个字符")
    private String contact;

    @Size(max = 500, message = "个人简介不能超过500个字符")
    private String bio;
}

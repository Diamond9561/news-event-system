package com.pengsisi.newseventbackend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserUpdateRequest {

    private String realName;

    @NotNull(message = "角色不能为空")
    private Long roleId;

    private Integer status;

    private String password;
}

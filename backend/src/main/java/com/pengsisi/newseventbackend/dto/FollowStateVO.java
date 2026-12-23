package com.pengsisi.newseventbackend.dto;

import lombok.Data;

@Data
public class FollowStateVO {

    private Boolean followed;
    private Long id;
    private Boolean special;
}

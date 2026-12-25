package com.pengsisi.newseventbackend.dto;

import lombok.Data;

@Data
public class LikeStateVO {
    private boolean liked;
    private long count;

    public LikeStateVO() {
    }

    public LikeStateVO(boolean liked, long count) {
        this.liked = liked;
        this.count = count;
    }
}

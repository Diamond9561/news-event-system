package com.pengsisi.newseventbackend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class CommentVO {
    private Long id;
    private Long newsId;
    private String newsTitle;
    private Long userId;
    private String userName;
    private String avatar;
    private Long parentId;
    private Long replyToUserId;
    private String replyToUserName;
    private String content;
    private String auditStatus;
    private Integer likeCount;
    private Integer replyCount;
    private Boolean liked;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    private List<CommentVO> children = new ArrayList<>();
}

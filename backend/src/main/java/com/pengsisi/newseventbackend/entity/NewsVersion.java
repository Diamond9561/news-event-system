package com.pengsisi.newseventbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("news_version")
public class NewsVersion {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long newsId;
    private Integer versionNo;
    private String title;
    private String summary;
    private String keyPoints;
    private String content;
    private Long categoryId;
    private String status;
    private String changeNote;
    private Long editorId;
    private LocalDateTime createTime;
}

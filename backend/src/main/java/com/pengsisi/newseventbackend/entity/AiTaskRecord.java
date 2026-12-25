package com.pengsisi.newseventbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ai_task_record")
public class AiTaskRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String taskType;
    private String provider;
    private String model;
    private String mode;
    private Integer success;
    private Long durationMs;
    private Integer promptTokens;
    private Integer completionTokens;
    private String requestSummary;
    private String responseSummary;
    private String errorMessage;
    private LocalDateTime createTime;
}

package com.pengsisi.newseventbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("data_backup_record")
public class DataBackupRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String backupName;
    private String backupPath;
    private Long fileSize;
    private String status;
    private Long operatorId;
    private Long operationLogId;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime finishTime;
}

package com.pengsisi.newseventbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("news_import_record")
public class NewsImportRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long editorId;

    private String fileName;

    private Integer totalRows;

    private Integer validRows;

    private Integer duplicateRows;

    private Integer invalidRows;

    private Integer importedRows;

    private String reportJson;

    private LocalDateTime createTime;
}

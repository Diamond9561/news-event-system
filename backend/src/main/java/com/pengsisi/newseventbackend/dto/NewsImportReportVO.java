package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.List;

@Data
public class NewsImportReportVO {

    private Integer totalRows;
    private Integer validCount;
    private Integer duplicateCount;
    private Integer invalidCount;
    private Integer importedCount;
    private List<NewsImportRowVO> rows;
}

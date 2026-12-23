package com.pengsisi.newseventbackend.dto;

import lombok.Data;

@Data
public class NewsImportRowVO {

    private Integer rowNumber;
    private String title;
    private String sourceUrl;
    private String status;
    private String message;
}

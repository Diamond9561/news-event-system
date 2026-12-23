package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.List;

@Data
public class CategorySectionVO {

    private Long id;
    private String categoryCode;
    private String categoryName;
    private Integer sortOrder;
    private List<NewsBriefVO> news;
}

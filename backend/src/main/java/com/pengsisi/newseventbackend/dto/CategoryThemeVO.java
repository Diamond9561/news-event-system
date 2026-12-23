package com.pengsisi.newseventbackend.dto;

import com.pengsisi.newseventbackend.entity.NewsCategory;
import lombok.Data;

import java.util.List;

@Data
public class CategoryThemeVO {

    private NewsCategory category;
    private String themeIntro;
    private NewsBriefVO headline;
    private List<NewsBriefVO> slides;
    private List<NewsBriefVO> importantNews;
    private List<EventBriefVO> highFocusEvents;
    private String eventSectionTitle;
    private List<TagHeatVO> relatedTags;
    private Long newsTotal;
}

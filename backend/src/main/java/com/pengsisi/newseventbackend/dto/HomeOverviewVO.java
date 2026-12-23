package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.List;

@Data
public class HomeOverviewVO {

    private Long publishedNewsTotal;
    private Long trackingEventCount;
    private Long sourceCount;
    private Long recent7DaysCount;
    private List<EventBriefVO> highFocusEvents;
    private List<TagHeatVO> hotTags;
}

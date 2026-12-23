package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.List;

@Data
public class AnalystStatsVO {

    private Long followTotalCount;
    private Long followedEventCount;
    private Long followedCategoryCount;
    private Long followedTopicCount;
    private Long specialCount;
    private Long exportCount;
    private List<NewsTrendVO> topicNewsTrend;
}

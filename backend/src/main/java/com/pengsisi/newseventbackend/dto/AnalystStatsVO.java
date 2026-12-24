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
    private Long favoriteCount;
    private Long exportCount;
    private Long monthExportCount;
    private Long monthViewCount;
    private List<StatCountVO> followTypeStats;
    private List<StatCountVO> followCategoryStats;
    private List<FollowVO> followEvents;
    private List<NewsTrendVO> topicNewsTrend;
    private List<NewsTrendVO> activityTrend7;
    private List<NewsTrendVO> activityTrend30;
}

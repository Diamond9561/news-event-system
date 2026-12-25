package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import com.pengsisi.newseventbackend.entity.CarouselBanner;
import com.pengsisi.newseventbackend.entity.SysAnnouncement;

import java.util.List;

@Data
public class HomeOverviewVO {

    private Long publishedNewsTotal;
    private Long trackingEventCount;
    private Long sourceCount;
    private Long recent7DaysCount;
    private NewsBriefVO headline;
    private List<NewsBriefVO> heroSlides;
    private List<NewsBriefVO> latestChinaNews;
    private List<CategorySectionVO> categorySections;
    private List<EventBriefVO> highFocusEvents;
    private List<EventBriefVO> trackingEvents;
    private List<TagHeatVO> hotTags;
    private List<NewsBriefVO> hotNews;
    private List<CommentVO> latestComments;
    private List<SysAnnouncement> announcements;
    private List<CarouselBanner> carouselBanners;
}

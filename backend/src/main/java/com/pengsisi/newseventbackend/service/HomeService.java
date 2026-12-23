package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.dto.CategorySectionVO;
import com.pengsisi.newseventbackend.dto.HomeOverviewVO;
import com.pengsisi.newseventbackend.dto.NewsBriefVO;
import com.pengsisi.newseventbackend.entity.Event;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsCategory;
import com.pengsisi.newseventbackend.mapper.EventMapper;
import com.pengsisi.newseventbackend.mapper.NewsCategoryMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.NewsSourceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class HomeService {

    private static final ZoneId SHANGHAI_ZONE = ZoneId.of("Asia/Shanghai");

    private final NewsMapper newsMapper;
    private final EventMapper eventMapper;
    private final NewsSourceMapper newsSourceMapper;
    private final NewsCategoryMapper newsCategoryMapper;
    private final EventService eventService;
    private final NewsService newsService;
    private final TagService tagService;

    public HomeOverviewVO overview() {
        HomeOverviewVO vo = new HomeOverviewVO();
        vo.setPublishedNewsTotal(newsMapper.selectCount(
                new LambdaQueryWrapper<News>().eq(News::getStatus, "published")
        ));
        vo.setTrackingEventCount(eventMapper.selectCount(
                new LambdaQueryWrapper<Event>().eq(Event::getStatus, "tracking")
        ));
        vo.setSourceCount(newsSourceMapper.selectCount(null));

        LocalDate today = LocalDate.now(SHANGHAI_ZONE);
        LocalDateTime start = today.minusDays(6).atStartOfDay();
        LocalDateTime endExclusive = today.plusDays(1).atStartOfDay();
        vo.setRecent7DaysCount(newsMapper.selectCount(
                new LambdaQueryWrapper<News>()
                        .eq(News::getStatus, "published")
                        .ge(News::getPublishTime, start)
                        .lt(News::getPublishTime, endExclusive)
        ));

        List<News> latestChina = newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .eq(News::getStatus, "published")
                        .eq(News::getRegion, "中国")
                        .orderByDesc(News::getPublishTime)
                        .orderByDesc(News::getId)
                        .last("LIMIT 8")
        );
        if (!latestChina.isEmpty()) {
            vo.setHeadline(newsService.toBrief(latestChina.get(0)));
        }
        vo.setLatestChinaNews(latestChina.stream().limit(6).map(newsService::toBrief).toList());

        List<String> heroImages = List.of(
                "/images/demo/hero-aerospace.webp",
                "/images/demo/hero-high-speed-rail.webp",
                "/images/demo/hero-green-ecology.webp",
                "/images/demo/hero-tech-innovation.webp"
        );
        List<NewsBriefVO> heroSlides = new ArrayList<>();
        for (String heroImage : heroImages) {
            News heroNews = newsMapper.selectOne(
                    new LambdaQueryWrapper<News>()
                            .eq(News::getStatus, "published")
                            .eq(News::getRegion, "中国")
                            .eq(News::getCoverImage, heroImage)
                            .orderByDesc(News::getPublishTime)
                            .orderByDesc(News::getId)
                            .last("LIMIT 1")
            );
            if (heroNews != null) {
                heroSlides.add(newsService.toBrief(heroNews));
            }
        }
        vo.setHeroSlides(heroSlides);

        List<NewsCategory> categories = newsCategoryMapper.selectList(
                new LambdaQueryWrapper<NewsCategory>()
                        .eq(NewsCategory::getStatus, 1)
                        .orderByAsc(NewsCategory::getSortOrder)
                        .orderByAsc(NewsCategory::getId)
        );
        List<CategorySectionVO> sections = new ArrayList<>();
        for (NewsCategory category : categories) {
            if ("international".equals(category.getCategoryCode())) {
                continue;
            }
            sections.add(buildCategorySection(category, 4));
        }
        categories.stream()
                .filter(category -> "international".equals(category.getCategoryCode()))
                .findFirst()
                .ifPresent(category -> sections.add(buildCategorySection(category, 3)));
        vo.setCategorySections(sections);

        List<Event> highFocusEvents = eventMapper.selectList(
                new LambdaQueryWrapper<Event>()
                        .eq(Event::getFocusLevel, "high")
                        .last("ORDER BY (region = '中国') DESC, start_time DESC, id DESC LIMIT 6")
        );
        vo.setHighFocusEvents(highFocusEvents.stream().map(eventService::toBrief).toList());

        List<Event> trackingEvents = eventMapper.selectList(
                new LambdaQueryWrapper<Event>()
                        .eq(Event::getStatus, "tracking")
                        .last("ORDER BY (region = '中国') DESC, start_time DESC, id DESC LIMIT 6")
        );
        vo.setTrackingEvents(trackingEvents.stream().map(eventService::toBrief).toList());
        vo.setHotTags(tagService.hotTags(12));
        return vo;
    }

    private CategorySectionVO buildCategorySection(NewsCategory category, int limit) {
        CategorySectionVO section = new CategorySectionVO();
        section.setId(category.getId());
        section.setCategoryCode(category.getCategoryCode());
        section.setCategoryName(category.getCategoryName());
        section.setSortOrder(category.getSortOrder());
        List<News> news = newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .eq(News::getStatus, "published")
                        .eq(News::getCategoryId, category.getId())
                        .orderByDesc(News::getPublishTime)
                        .orderByDesc(News::getId)
                        .last("LIMIT " + limit)
        );
        section.setNews(news.stream().map(newsService::toBrief).toList());
        return section;
    }
}

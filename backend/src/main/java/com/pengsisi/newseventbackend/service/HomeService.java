package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.dto.CategorySectionVO;
import com.pengsisi.newseventbackend.dto.EventBriefVO;
import com.pengsisi.newseventbackend.dto.HomeOverviewVO;
import com.pengsisi.newseventbackend.dto.NewsBriefVO;
import com.pengsisi.newseventbackend.entity.CarouselBanner;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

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
    private final CarouselBannerService carouselBannerService;
    private final CommentService commentService;
    private final AnnouncementService announcementService;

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

        List<CarouselBanner> banners = carouselBannerService.listActive(8);
        vo.setCarouselBanners(banners);
        List<NewsBriefVO> bannerBriefs = new ArrayList<>();
        for (CarouselBanner banner : banners) {
            News linked = banner.getNewsId() == null ? null : newsMapper.selectById(banner.getNewsId());
            if (linked == null || !"published".equals(linked.getStatus())) continue;
            NewsBriefVO brief = newsService.toBrief(linked);
            brief.setTitle(linked.getTitle());
            brief.setSummary(banner.getSubtitle());
            brief.setCoverImage(linked.getCoverImage());
            brief.setSourceName(banner.getSourceName());
            bannerBriefs.add(brief);
        }

        List<News> allLatestChina = newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .eq(News::getStatus, "published")
                        .eq(News::getRegion, "中国")
                        .orderByDesc(News::getPublishTime)
                        .orderByDesc(News::getId)
        );
        Map<Long, Long> totalByCategory = allLatestChina.stream()
                .filter(news -> news.getCategoryId() != null)
                .collect(Collectors.groupingBy(News::getCategoryId, Collectors.counting()));
        Map<Long, Long> selectedByCategory = new HashMap<>();
        List<News> featured = new ArrayList<>();
        for (News news : allLatestChina) {
            Long categoryId = news.getCategoryId();
            if (categoryId == null) {
                continue;
            }
            long total = totalByCategory.getOrDefault(categoryId, 0L);
            long selected = selectedByCategory.getOrDefault(categoryId, 0L);
            if (total - selected <= 4) {
                continue;
            }
            featured.add(news);
            selectedByCategory.put(categoryId, selected + 1);
            if (featured.size() >= 9) {
                break;
            }
        }
        if (!featured.isEmpty()) {
            vo.setHeadline(newsService.toBrief(featured.get(0)));
        }
        int heroEnd = Math.min(featured.size(), 5);
        vo.setHeroSlides(featured.subList(Math.min(1, featured.size()), heroEnd)
                .stream().map(newsService::toBrief).toList());
        int latestEnd = Math.min(featured.size(), 9);
        vo.setLatestChinaNews(featured.subList(Math.min(5, featured.size()), latestEnd)
                .stream().map(newsService::toBrief).toList());
        if (!bannerBriefs.isEmpty()) {
            vo.setHeadline(bannerBriefs.get(0));
            vo.setHeroSlides(bannerBriefs.subList(1, bannerBriefs.size()));
        }
        Set<Long> featuredIds = featured.stream().map(News::getId).collect(Collectors.toSet());

        List<NewsCategory> categories = newsCategoryMapper.selectList(
                new LambdaQueryWrapper<NewsCategory>()
                        .eq(NewsCategory::getStatus, 1)
                        .orderByAsc(NewsCategory::getSortOrder)
                        .orderByAsc(NewsCategory::getId)
        );
        List<CategorySectionVO> sections = new ArrayList<>();
        for (NewsCategory category : categories) {
            if ("news".equals(category.getCategoryCode()) || "international".equals(category.getCategoryCode())) {
                continue;
            }
            sections.add(buildCategorySection(category, 4, featuredIds));
        }
        categories.stream()
                .filter(category -> "international".equals(category.getCategoryCode()))
                .findFirst()
                .ifPresent(category -> sections.add(buildCategorySection(category, 4, featuredIds)));
        vo.setCategorySections(sections);

        List<Event> allHighFocusEvents = eventMapper.selectList(
                new LambdaQueryWrapper<Event>()
                        .eq(Event::getFocusLevel, "high")
                        .last("ORDER BY (region = '中国') DESC, start_time DESC, id DESC")
        );
        Set<Long> usedEventIds = new HashSet<>();
        Set<String> usedCovers = new HashSet<>();
        List<EventBriefVO> highFocusEvents = pickUniqueCoverEvents(allHighFocusEvents, usedEventIds, usedCovers, 4);
        vo.setHighFocusEvents(highFocusEvents);

        List<Event> allTrackingEvents = eventMapper.selectList(
                new LambdaQueryWrapper<Event>()
                        .eq(Event::getStatus, "tracking")
                        .last("ORDER BY (region = '中国') DESC, start_time DESC, id DESC")
        );
        List<EventBriefVO> trackingEvents = pickUniqueCoverEvents(allTrackingEvents, usedEventIds, usedCovers, 3);
        vo.setTrackingEvents(trackingEvents);
        vo.setHotTags(tagService.hotTags(12));
        vo.setHotNews(buildHotNews());
        vo.setLatestComments(commentService.latestApproved(6));
        vo.setAnnouncements(announcementService.listActive(5));
        return vo;
    }

    private List<NewsBriefVO> buildHotNews() {
        List<News> candidates = newsMapper.selectList(
                new LambdaQueryWrapper<News>()
                        .eq(News::getStatus, "published")
                        .isNotNull(News::getCoverImage)
                        .ne(News::getCoverImage, "")
                        .notLike(News::getCoverImage, "/images/demo/category-%")
                        .orderByDesc(News::getViewCount)
                        .orderByDesc(News::getPublishTime)
                        .last("LIMIT 30")
        );
        Set<String> usedCovers = new HashSet<>();
        return candidates.stream()
                .filter(item -> usedCovers.add(item.getCoverImage()))
                .limit(10)
                .map(newsService::toBrief)
                .toList();
    }

    private List<EventBriefVO> pickUniqueCoverEvents(
            List<Event> candidates, Set<Long> usedEventIds, Set<String> usedCovers, int limit
    ) {
        List<EventBriefVO> result = new ArrayList<>();
        for (Event event : candidates) {
            if (usedEventIds.contains(event.getId())) {
                continue;
            }
            String cover = event.getCoverImage();
            String key = cover != null && !cover.isBlank() ? cover : "id:" + event.getId();
            if (!usedCovers.add(key)) {
                continue;
            }
            usedEventIds.add(event.getId());
            result.add(eventService.toBrief(event));
            if (result.size() >= limit) {
                break;
            }
        }
        return result;
    }

    private CategorySectionVO buildCategorySection(NewsCategory category, int limit, Set<Long> featuredIds) {
        CategorySectionVO section = new CategorySectionVO();
        section.setId(category.getId());
        section.setCategoryCode(category.getCategoryCode());
        section.setCategoryName(category.getCategoryName());
        section.setSortOrder(category.getSortOrder());
        LambdaQueryWrapper<News> wrapper = new LambdaQueryWrapper<News>()
                .eq(News::getStatus, "published")
                .eq(News::getCategoryId, category.getId())
                .isNotNull(News::getCoverImage)
                .ne(News::getCoverImage, "")
                .notLike(News::getCoverImage, "/images/demo/category-%")
                .orderByDesc(News::getPublishTime)
                .orderByDesc(News::getId)
                .last("LIMIT 30");
        if (!featuredIds.isEmpty()) {
            wrapper.notIn(News::getId, featuredIds);
        }
        List<News> news = newsMapper.selectList(wrapper);
        Set<String> usedCovers = new HashSet<>();
        section.setNews(news.stream()
                .filter(item -> usedCovers.add(item.getCoverImage()))
                .limit(limit)
                .map(newsService::toBrief).toList());
        return section;
    }
}

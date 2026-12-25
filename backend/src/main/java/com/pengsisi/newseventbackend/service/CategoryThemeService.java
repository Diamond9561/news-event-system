package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.CategoryThemeVO;
import com.pengsisi.newseventbackend.dto.EventBriefVO;
import com.pengsisi.newseventbackend.dto.NewsBriefVO;
import com.pengsisi.newseventbackend.dto.TagHeatVO;
import com.pengsisi.newseventbackend.entity.Event;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsCategory;
import com.pengsisi.newseventbackend.entity.NewsTag;
import com.pengsisi.newseventbackend.entity.Tag;
import com.pengsisi.newseventbackend.mapper.EventMapper;
import com.pengsisi.newseventbackend.mapper.NewsCategoryMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.NewsTagMapper;
import com.pengsisi.newseventbackend.mapper.TagMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryThemeService {

    private final NewsCategoryMapper newsCategoryMapper;
    private final NewsMapper newsMapper;
    private final EventMapper eventMapper;
    private final NewsTagMapper newsTagMapper;
    private final TagMapper tagMapper;
    private final NewsService newsService;
    private final EventService eventService;
    private final TagService tagService;

    public CategoryThemeVO theme(Long categoryId) {
        NewsCategory category = newsCategoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BizException(404, "分类不存在");
        }
        boolean aggregate = "news".equals(category.getCategoryCode());
        boolean international = "international".equals(category.getCategoryCode());
        LambdaQueryWrapper<News> base = new LambdaQueryWrapper<News>()
                .eq(News::getStatus, "published")
                .isNotNull(News::getCoverImage)
                .ne(News::getCoverImage, "")
                .notLike(News::getCoverImage, "/images/demo/category-%");
        if (!aggregate) {
            base.eq(News::getCategoryId, categoryId);
            if (!international) {
                base.eq(News::getRegion, "中国");
            }
        }
        base.orderByDesc(News::getPublishTime).orderByDesc(News::getId);
        List<News> queriedNews = newsMapper.selectList(base);
        Set<String> uniqueCovers = new HashSet<>();
        List<News> allNews = queriedNews.stream()
                .filter(item -> uniqueCovers.add(item.getCoverImage()))
                .toList();

        CategoryThemeVO vo = new CategoryThemeVO();
        vo.setCategory(category);
        vo.setThemeIntro(introOf(category.getCategoryCode()));
        vo.setNewsTotal((long) allNews.size());
        if (!allNews.isEmpty()) {
            vo.setHeadline(newsService.toBrief(allNews.get(0)));
            int slideCount = Math.min(4, Math.max(0, allNews.size() - 2));
            int slideStart = 1;
            int slideEnd = Math.min(allNews.size(), slideStart + slideCount);
            vo.setSlides(allNews.subList(slideStart, slideEnd).stream().map(newsService::toBrief).toList());
            int importantStart = slideEnd;
            int importantEnd = Math.min(allNews.size(), importantStart + 6);
            vo.setImportantNews(allNews.subList(importantStart, importantEnd).stream()
                    .map(newsService::toBrief).toList());
        } else {
            vo.setSlides(List.of());
            vo.setImportantNews(List.of());
        }

        List<EventBriefVO> events = buildEvents(category, allNews);
        vo.setHighFocusEvents(events);
        String eventLevel = events.stream()
                .map(EventBriefVO::getFocusLevel)
                .filter(StringUtils::hasText)
                .findFirst()
                .orElse(null);
        vo.setEventSectionTitle(eventTitle(eventLevel));
        vo.setRelatedTags(aggregate ? tagService.hotTags(12) : relatedTags(allNews));
        return vo;
    }

    private List<TagHeatVO> relatedTags(List<News> news) {
        if (news.isEmpty()) {
            return List.of();
        }
        List<Long> newsIds = news.stream().map(News::getId).toList();
        List<NewsTag> relations = newsTagMapper.selectList(
                new LambdaQueryWrapper<NewsTag>().in(NewsTag::getNewsId, newsIds)
        );
        if (relations.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> countMap = relations.stream()
                .collect(Collectors.groupingBy(NewsTag::getTagId, Collectors.counting()));
        Map<Long, Tag> tagMap = tagMapper.selectBatchIds(countMap.keySet()).stream()
                .collect(Collectors.toMap(Tag::getId, Function.identity()));
        return countMap.entrySet().stream()
                .filter(entry -> tagMap.containsKey(entry.getKey()))
                .map(entry -> new TagHeatVO(
                        entry.getKey(),
                        tagMap.get(entry.getKey()).getTagName(),
                        entry.getValue()
                ))
                .sorted(Comparator.comparing(TagHeatVO::getCount).reversed()
                        .thenComparing(TagHeatVO::getTagName))
                .limit(12)
                .toList();
    }

    private List<EventBriefVO> buildEvents(NewsCategory category, List<News> news) {
        boolean aggregate = "news".equals(category.getCategoryCode());
        Set<Long> eventIds = new HashSet<>();
        for (News item : news) {
            if (item.getEventId() != null) {
                eventIds.add(item.getEventId());
            }
        }
        if (!aggregate && eventIds.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<Event> eventWrapper = new LambdaQueryWrapper<>();
        if (!aggregate) {
            eventWrapper.in(Event::getId, eventIds);
        }
        List<Event> related = eventMapper.selectList(eventWrapper);
        if (related.isEmpty()) {
            return List.of();
        }
        boolean hasHigh = related.stream().anyMatch(event -> "high".equals(event.getFocusLevel()));
        String targetLevel = hasHigh ? "high" : related.stream().anyMatch(event -> "watch".equals(event.getFocusLevel()))
                ? "watch" : "normal";
        List<Event> ordered = related.stream()
                .filter(event -> targetLevel.equals(event.getFocusLevel()))
                .sorted(Comparator
                        .comparing((Event event) -> "中国".equals(event.getRegion()) ? 0 : 1)
                        .thenComparing(Event::getStartTime, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Event::getId, Comparator.reverseOrder()))
                .toList();
        List<EventBriefVO> result = new ArrayList<>();
        Set<String> usedCovers = new HashSet<>();
        for (Event event : ordered) {
            String cover = event.getCoverImage();
            if (StringUtils.hasText(cover) && !usedCovers.add(cover)) {
                continue;
            }
            result.add(eventService.toBrief(event));
            if (result.size() >= 4) {
                break;
            }
        }
        return result;
    }

    private String eventTitle(String level) {
        if ("high".equals(level)) {
            return "高度关注事件";
        }
        if ("watch".equals(level)) {
            return "重点关注事件";
        }
        if ("normal".equals(level)) {
            return "相关事件";
        }
        return "相关事件";
    }

    private String introOf(String code) {
        return switch (code) {
            case "news" -> "聚合各分类最新新闻，按发布时间倒序呈现。";
            case "politics" -> "聚焦国家治理、全过程人民民主与法治建设等时政议题。";
            case "diplomacy" -> "追踪中国外交、周边合作与全球治理进程。";
            case "international" -> "观察全球安全、能源、供应链与人道议题。";
            case "economy" -> "关注高水平开放、产业升级与区域协调发展。";
            case "technology" -> "聚焦航天、人工智能、算力与教育科技人才。";
            case "society" -> "关注乡村振兴、民生保障、健康中国与社会治理。";
            case "culture" -> "呈现文化传承、文化遗产保护与文旅融合。";
            case "sports" -> "关注竞技体育、全民健身与体育产业。";
            case "ecology" -> "追踪污染防治、生态修复与绿色低碳转型。";
            default -> "分类主题新闻。";
        };
    }
}

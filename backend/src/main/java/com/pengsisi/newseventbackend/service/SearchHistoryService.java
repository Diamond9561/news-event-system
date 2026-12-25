package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.entity.SearchHistory;
import com.pengsisi.newseventbackend.mapper.SearchHistoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SearchHistoryService {
    private final SearchHistoryMapper searchHistoryMapper;

    public void record(Long userId, String keyword, long resultCount) {
        if (userId == null || !StringUtils.hasText(keyword)) return;
        String value = keyword.trim();
        if (value.length() > 128) value = value.substring(0, 128);
        searchHistoryMapper.delete(
                new LambdaQueryWrapper<SearchHistory>()
                        .eq(SearchHistory::getUserId, userId)
                        .eq(SearchHistory::getKeyword, value)
        );
        SearchHistory history = new SearchHistory();
        history.setUserId(userId);
        history.setKeyword(value);
        history.setResultCount((int) Math.min(resultCount, Integer.MAX_VALUE));
        searchHistoryMapper.insert(history);
    }

    public List<SearchHistory> recent(Long userId, int limit) {
        if (userId == null) return List.of();
        return searchHistoryMapper.selectList(
                new LambdaQueryWrapper<SearchHistory>()
                        .eq(SearchHistory::getUserId, userId)
                        .orderByDesc(SearchHistory::getCreateTime)
                        .last("LIMIT " + Math.max(1, Math.min(limit, 50)))
        );
    }

    public void clear(Long userId) {
        if (userId == null) return;
        searchHistoryMapper.delete(
                new LambdaQueryWrapper<SearchHistory>().eq(SearchHistory::getUserId, userId)
        );
    }

    public List<Map<String, Object>> hot(int limit) {
        List<SearchHistory> all = searchHistoryMapper.selectList(null);
        Map<String, Long> counts = all.stream().collect(Collectors.groupingBy(SearchHistory::getKeyword, Collectors.counting()));
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()))
                .limit(Math.max(1, Math.min(limit, 20)))
                .map(entry -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("keyword", entry.getKey());
                    item.put("count", entry.getValue());
                    return item;
                })
                .collect(Collectors.toCollection(ArrayList::new));
    }
}

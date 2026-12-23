package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.NewsSourceSaveRequest;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsSource;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.NewsSourceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NewsSourceService {

    private final NewsSourceMapper newsSourceMapper;
    private final NewsMapper newsMapper;

    public List<NewsSource> list(String keyword, Integer status) {
        LambdaQueryWrapper<NewsSource> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(NewsSource::getSourceName, keyword.trim());
        }
        if (status != null) {
            wrapper.eq(NewsSource::getStatus, status);
        }
        wrapper.orderByAsc(NewsSource::getId);
        return newsSourceMapper.selectList(wrapper);
    }

    public Long create(NewsSourceSaveRequest req) {
        String name = req.getSourceName().trim();
        Long count = newsSourceMapper.selectCount(
                new LambdaQueryWrapper<NewsSource>().eq(NewsSource::getSourceName, name)
        );
        if (count > 0) {
            throw new BizException(409, "信源名称已存在");
        }
        NewsSource source = new NewsSource();
        source.setSourceName(name);
        source.setSourceType(req.getSourceType());
        source.setHomepage(req.getHomepage());
        source.setTrustLevel(req.getTrustLevel() != null ? req.getTrustLevel() : "normal");
        source.setStatus(req.getStatus() != null ? req.getStatus() : 1);
        newsSourceMapper.insert(source);
        return source.getId();
    }

    public void update(Long id, NewsSourceSaveRequest req) {
        NewsSource exist = newsSourceMapper.selectById(id);
        if (exist == null) {
            throw new BizException(404, "信源不存在");
        }
        String name = req.getSourceName().trim();
        Long count = newsSourceMapper.selectCount(
                new LambdaQueryWrapper<NewsSource>()
                        .eq(NewsSource::getSourceName, name)
                        .ne(NewsSource::getId, id)
        );
        if (count > 0) {
            throw new BizException(409, "信源名称已存在");
        }
        exist.setSourceName(name);
        exist.setSourceType(req.getSourceType());
        exist.setHomepage(req.getHomepage());
        exist.setTrustLevel(req.getTrustLevel() != null ? req.getTrustLevel() : "normal");
        exist.setStatus(req.getStatus() != null ? req.getStatus() : 1);
        newsSourceMapper.updateById(exist);
    }

    public void delete(Long id) {
        NewsSource exist = newsSourceMapper.selectById(id);
        if (exist == null) {
            throw new BizException(404, "信源不存在");
        }
        Long newsCount = newsMapper.selectCount(
                new LambdaQueryWrapper<News>().eq(News::getSourceId, id)
        );
        if (newsCount > 0) {
            throw new BizException(409, "该信源已被新闻引用，无法删除");
        }
        newsSourceMapper.deleteById(id);
    }
}

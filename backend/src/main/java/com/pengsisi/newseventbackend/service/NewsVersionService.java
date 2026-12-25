package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsVersion;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.NewsVersionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NewsVersionService {
    private final NewsVersionMapper versionMapper;
    private final NewsMapper newsMapper;

    public List<NewsVersion> list(Long newsId) {
        return versionMapper.selectList(
                new LambdaQueryWrapper<NewsVersion>()
                        .eq(NewsVersion::getNewsId, newsId)
                        .orderByDesc(NewsVersion::getVersionNo)
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public NewsVersion snapshot(News news, Long editorId, String changeNote) {
        int next = list(news.getId()).stream().mapToInt(v -> v.getVersionNo() == null ? 0 : v.getVersionNo()).max().orElse(0) + 1;
        NewsVersion version = new NewsVersion();
        version.setNewsId(news.getId());
        version.setVersionNo(next);
        version.setTitle(news.getTitle());
        version.setSummary(news.getSummary());
        version.setKeyPoints(news.getKeyPoints());
        version.setContent(news.getContent());
        version.setCategoryId(news.getCategoryId());
        version.setStatus(news.getStatus());
        version.setChangeNote(StringUtils.hasText(changeNote) ? changeNote : "编辑保存自动生成版本");
        version.setEditorId(editorId);
        versionMapper.insert(version);
        return version;
    }

    @Transactional(rollbackFor = Exception.class)
    public News rollback(Long newsId, Long versionId, Long editorId) {
        News news = newsMapper.selectById(newsId);
        if (news == null) throw new BizException(404, "新闻不存在");
        if (!"draft".equals(news.getStatus()) && !"rejected".equals(news.getStatus())) {
            throw new BizException(409, "只有草稿或已驳回稿件可以回滚版本");
        }
        NewsVersion target = versionMapper.selectById(versionId);
        if (target == null || !newsId.equals(target.getNewsId())) {
            throw new BizException(404, "历史版本不存在");
        }
        snapshot(news, editorId, "回滚前自动保存（回滚至版本 " + target.getVersionNo() + "）");
        news.setTitle(target.getTitle());
        news.setSummary(target.getSummary());
        news.setKeyPoints(target.getKeyPoints());
        news.setContent(target.getContent());
        if (target.getCategoryId() != null) news.setCategoryId(target.getCategoryId());
        newsMapper.updateById(news);
        return news;
    }
}

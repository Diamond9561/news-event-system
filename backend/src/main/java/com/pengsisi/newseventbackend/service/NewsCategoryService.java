package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.NewsCategorySaveRequest;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.NewsCategory;
import com.pengsisi.newseventbackend.mapper.NewsCategoryMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NewsCategoryService {

    private final NewsCategoryMapper newsCategoryMapper;
    private final NewsMapper newsMapper;

    public List<NewsCategory> list(String keyword, Integer status) {
        LambdaQueryWrapper<NewsCategory> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(NewsCategory::getCategoryName, keyword.trim())
                    .or().like(NewsCategory::getCategoryCode, keyword.trim()));
        }
        if (status != null) {
            wrapper.eq(NewsCategory::getStatus, status);
        }
        wrapper.orderByAsc(NewsCategory::getSortOrder).orderByAsc(NewsCategory::getId);
        return newsCategoryMapper.selectList(wrapper);
    }

    public Long create(NewsCategorySaveRequest req) {
        validateUnique(req, null);
        NewsCategory category = new NewsCategory();
        category.setCategoryCode(req.getCategoryCode().trim());
        category.setCategoryName(req.getCategoryName().trim());
        category.setSortOrder(req.getSortOrder() != null ? req.getSortOrder() : 0);
        category.setStatus(req.getStatus() != null ? req.getStatus() : 1);
        newsCategoryMapper.insert(category);
        return category.getId();
    }

    public void update(Long id, NewsCategorySaveRequest req) {
        NewsCategory exist = newsCategoryMapper.selectById(id);
        if (exist == null) {
            throw new BizException(404, "分类不存在");
        }
        if ("news".equals(exist.getCategoryCode()) && !"news".equals(req.getCategoryCode().trim())) {
            throw new BizException(409, "综合资讯是系统内置频道，不能修改分类编码");
        }
        validateUnique(req, id);
        exist.setCategoryCode(req.getCategoryCode().trim());
        exist.setCategoryName(req.getCategoryName().trim());
        exist.setSortOrder(req.getSortOrder() != null ? req.getSortOrder() : 0);
        exist.setStatus(req.getStatus() != null ? req.getStatus() : 1);
        newsCategoryMapper.updateById(exist);
    }

    public void delete(Long id) {
        NewsCategory exist = newsCategoryMapper.selectById(id);
        if (exist == null) {
            throw new BizException(404, "分类不存在");
        }
        if ("news".equals(exist.getCategoryCode())) {
            throw new BizException(409, "综合资讯是系统内置频道，不能删除");
        }
        Long newsCount = newsMapper.selectCount(
                new LambdaQueryWrapper<News>().eq(News::getCategoryId, id)
        );
        if (newsCount > 0) {
            throw new BizException(409, "该分类已被新闻引用，无法删除");
        }
        newsCategoryMapper.deleteById(id);
    }

    private void validateUnique(NewsCategorySaveRequest req, Long excludeId) {
        String code = req.getCategoryCode().trim();
        String name = req.getCategoryName().trim();
        Long codeCount = newsCategoryMapper.selectCount(
                new LambdaQueryWrapper<NewsCategory>()
                        .eq(NewsCategory::getCategoryCode, code)
                        .ne(excludeId != null, NewsCategory::getId, excludeId)
        );
        if (codeCount > 0) {
            throw new BizException(409, "分类编码已存在");
        }
        Long nameCount = newsCategoryMapper.selectCount(
                new LambdaQueryWrapper<NewsCategory>()
                        .eq(NewsCategory::getCategoryName, name)
                        .ne(excludeId != null, NewsCategory::getId, excludeId)
        );
        if (nameCount > 0) {
            throw new BizException(409, "分类名称已存在");
        }
    }
}

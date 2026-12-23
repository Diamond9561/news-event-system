package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.TagSaveRequest;
import com.pengsisi.newseventbackend.entity.NewsTag;
import com.pengsisi.newseventbackend.entity.Tag;
import com.pengsisi.newseventbackend.mapper.NewsTagMapper;
import com.pengsisi.newseventbackend.mapper.TagMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TagService {

    private final TagMapper tagMapper;
    private final NewsTagMapper newsTagMapper;

    public List<Tag> list(String keyword, Integer status) {
        LambdaQueryWrapper<Tag> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Tag::getTagName, keyword.trim());
        }
        if (status != null) {
            wrapper.eq(Tag::getStatus, status);
        }
        wrapper.orderByAsc(Tag::getId);
        return tagMapper.selectList(wrapper);
    }

    public Long create(TagSaveRequest req) {
        String name = req.getTagName().trim();
        Long count = tagMapper.selectCount(
                new LambdaQueryWrapper<Tag>().eq(Tag::getTagName, name)
        );
        if (count > 0) {
            throw new BizException(409, "标签名称已存在");
        }
        Tag tag = new Tag();
        tag.setTagName(name);
        tag.setTagType(req.getTagType());
        tag.setStatus(req.getStatus() != null ? req.getStatus() : 1);
        tagMapper.insert(tag);
        return tag.getId();
    }

    public void update(Long id, TagSaveRequest req) {
        Tag exist = tagMapper.selectById(id);
        if (exist == null) {
            throw new BizException(404, "标签不存在");
        }
        String name = req.getTagName().trim();
        Long count = tagMapper.selectCount(
                new LambdaQueryWrapper<Tag>()
                        .eq(Tag::getTagName, name)
                        .ne(Tag::getId, id)
        );
        if (count > 0) {
            throw new BizException(409, "标签名称已存在");
        }
        exist.setTagName(name);
        exist.setTagType(req.getTagType());
        exist.setStatus(req.getStatus() != null ? req.getStatus() : 1);
        tagMapper.updateById(exist);
    }

    public void delete(Long id) {
        Tag exist = tagMapper.selectById(id);
        if (exist == null) {
            throw new BizException(404, "标签不存在");
        }
        Long relationCount = newsTagMapper.selectCount(
                new LambdaQueryWrapper<NewsTag>().eq(NewsTag::getTagId, id)
        );
        if (relationCount > 0) {
            throw new BizException(409, "该标签已被新闻引用，无法删除");
        }
        tagMapper.deleteById(id);
    }
}

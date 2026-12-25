package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.entity.SysDict;
import com.pengsisi.newseventbackend.mapper.SysDictMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DictService {
    private final SysDictMapper dictMapper;

    public List<SysDict> list(String type) {
        LambdaQueryWrapper<SysDict> wrapper = new LambdaQueryWrapper<SysDict>().eq(SysDict::getStatus, 1);
        if (StringUtils.hasText(type)) {
            wrapper.eq(SysDict::getDictType, type.trim());
        }
        wrapper.orderByAsc(SysDict::getDictType).orderByAsc(SysDict::getSortOrder).orderByAsc(SysDict::getId);
        return dictMapper.selectList(wrapper);
    }

    public List<SysDict> listAll(String type) {
        LambdaQueryWrapper<SysDict> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(type)) {
            wrapper.eq(SysDict::getDictType, type.trim());
        }
        wrapper.orderByAsc(SysDict::getDictType).orderByAsc(SysDict::getSortOrder);
        return dictMapper.selectList(wrapper);
    }

    public SysDict save(SysDict dict) {
        if (dict.getId() == null) {
            dictMapper.insert(dict);
        } else {
            dictMapper.updateById(dict);
        }
        return dict;
    }

    public void delete(Long id) {
        dictMapper.deleteById(id);
    }
}

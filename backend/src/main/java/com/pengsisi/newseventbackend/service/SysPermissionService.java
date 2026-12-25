package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.entity.SysPermission;
import com.pengsisi.newseventbackend.mapper.SysPermissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SysPermissionService {
    private final SysPermissionMapper permissionMapper;

    public List<SysPermission> list(String module) {
        LambdaQueryWrapper<SysPermission> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(module)) {
            wrapper.eq(SysPermission::getModule, module.trim());
        }
        wrapper.orderByAsc(SysPermission::getModule).orderByAsc(SysPermission::getId);
        return permissionMapper.selectList(wrapper);
    }

    public SysPermission save(SysPermission permission) {
        if (!StringUtils.hasText(permission.getPermissionCode()) || !StringUtils.hasText(permission.getPermissionName())) {
            throw new BizException(400, "权限名称和权限编码不能为空");
        }
        if (permission.getId() == null) {
            permissionMapper.insert(permission);
        } else {
            permissionMapper.updateById(permission);
        }
        return permission;
    }

    public void delete(Long id) {
        permissionMapper.deleteById(id);
    }
}

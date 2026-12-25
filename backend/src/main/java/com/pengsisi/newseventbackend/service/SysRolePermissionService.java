package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.entity.SysPermission;
import com.pengsisi.newseventbackend.entity.SysRole;
import com.pengsisi.newseventbackend.entity.SysRolePermission;
import com.pengsisi.newseventbackend.entity.SysUser;
import com.pengsisi.newseventbackend.mapper.SysPermissionMapper;
import com.pengsisi.newseventbackend.mapper.SysRoleMapper;
import com.pengsisi.newseventbackend.mapper.SysRolePermissionMapper;
import com.pengsisi.newseventbackend.mapper.SysUserMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysRolePermissionService {

    private final SysRolePermissionMapper rolePermissionMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;

    public boolean hasPermission(Long userId, String permissionCode) {
        if (userId == null || permissionCode == null) {
            return false;
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            return false;
        }
        SysRole role = roleMapper.selectById(user.getRoleId());
        SysPermission permission = permissionMapper.selectOne(
                new LambdaQueryWrapper<SysPermission>()
                        .eq(SysPermission::getPermissionCode, permissionCode)
                        .eq(SysPermission::getStatus, 1)
        );
        if (role == null || permission == null) {
            return false;
        }
        return rolePermissionMapper.selectCount(
                new LambdaQueryWrapper<SysRolePermission>()
                        .eq(SysRolePermission::getRoleId, role.getId())
                        .eq(SysRolePermission::getPermissionId, permission.getId())
        ) > 0;
    }

    public void require(HttpServletRequest request, String permissionCode) {
        Long userId = (Long) request.getAttribute("currentUserId");
        if (userId == null) {
            throw new BizException(401, "未登录或登录已失效");
        }
        if (!hasPermission(userId, permissionCode)) {
            throw new BizException(403, "无权限执行该操作：" + permissionCode);
        }
    }

    public List<Long> permissionIdsByRole(Long roleId) {
        if (roleId == null) {
            return List.of();
        }
        return rolePermissionMapper.selectList(
                        new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, roleId)
                ).stream().map(SysRolePermission::getPermissionId).toList();
    }

    public List<String> permissionCodesByUser(Long userId) {
        if (userId == null) {
            return List.of();
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            return List.of();
        }
        List<Long> permissionIds = permissionIdsByRole(user.getRoleId());
        if (permissionIds.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> enabled = permissionMapper.selectList(
                new LambdaQueryWrapper<SysPermission>()
                        .in(SysPermission::getId, permissionIds)
                        .eq(SysPermission::getStatus, 1)
        ).stream().map(SysPermission::getId).collect(Collectors.toSet());
        return permissionMapper.selectBatchIds(permissionIds).stream()
                .filter(p -> enabled.contains(p.getId()))
                .map(SysPermission::getPermissionCode)
                .toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public void assign(Long roleId, List<Long> permissionIds) {
        if (roleId == null || roleMapper.selectById(roleId) == null) {
            throw new BizException(404, "角色不存在");
        }
        rolePermissionMapper.delete(
                new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, roleId)
        );
        if (permissionIds == null) {
            return;
        }
        for (Long permissionId : permissionIds.stream().filter(java.util.Objects::nonNull).distinct().toList()) {
            if (permissionMapper.selectById(permissionId) == null) {
                continue;
            }
            SysRolePermission relation = new SysRolePermission();
            relation.setRoleId(roleId);
            relation.setPermissionId(permissionId);
            rolePermissionMapper.insert(relation);
        }
    }
}

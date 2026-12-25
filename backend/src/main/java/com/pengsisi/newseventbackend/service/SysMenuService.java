package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.MenuTreeVO;
import com.pengsisi.newseventbackend.entity.SysMenu;
import com.pengsisi.newseventbackend.entity.SysRoleMenu;
import com.pengsisi.newseventbackend.entity.SysUser;
import com.pengsisi.newseventbackend.mapper.SysMenuMapper;
import com.pengsisi.newseventbackend.mapper.SysRoleMenuMapper;
import com.pengsisi.newseventbackend.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysMenuService {
    private final SysMenuMapper menuMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysUserMapper userMapper;

    public List<MenuTreeVO> treeForUser(Long userId) {
        if (userId == null) return List.of();
        SysUser user = userMapper.selectById(userId);
        if (user == null) return List.of();
        Set<Long> allowedIds = roleMenuMapper.selectList(
                new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, user.getRoleId())
        ).stream().map(SysRoleMenu::getMenuId).collect(Collectors.toSet());
        List<SysMenu> menus = menuMapper.selectList(
                new LambdaQueryWrapper<SysMenu>()
                        .eq(SysMenu::getStatus, 1)
                        .eq(SysMenu::getVisible, 1)
                        .orderByAsc(SysMenu::getSortOrder)
                        .orderByAsc(SysMenu::getId)
        ).stream().filter(menu -> allowedIds.contains(menu.getId())).toList();
        return buildTree(menus);
    }

    public List<SysMenu> listAll() {
        return menuMapper.selectList(
                new LambdaQueryWrapper<SysMenu>().orderByAsc(SysMenu::getSortOrder).orderByAsc(SysMenu::getId)
        );
    }

    public List<MenuTreeVO> fullTree() {
        return buildTree(listAll());
    }

    public SysMenu save(SysMenu menu) {
        if (!StringUtils.hasText(menu.getMenuName()) || !StringUtils.hasText(menu.getMenuCode())) {
            throw new BizException(400, "菜单名称和菜单编码不能为空");
        }
        if (menu.getId() == null) menuMapper.insert(menu);
        else menuMapper.updateById(menu);
        return menu;
    }

    public void delete(Long id) {
        menuMapper.deleteById(id);
    }

    private List<MenuTreeVO> buildTree(List<SysMenu> menus) {
        Map<Long, MenuTreeVO> map = new LinkedHashMap<>();
        for (SysMenu menu : menus) {
            MenuTreeVO vo = new MenuTreeVO();
            vo.setId(menu.getId());
            vo.setParentId(menu.getParentId());
            vo.setMenuCode(menu.getMenuCode());
            vo.setMenuName(menu.getMenuName());
            vo.setMenuPath(menu.getMenuPath());
            vo.setMenuIcon(menu.getMenuIcon());
            vo.setMenuType(menu.getMenuType());
            vo.setPermissionCode(menu.getPermissionCode());
            vo.setSortOrder(menu.getSortOrder());
            vo.setVisible(menu.getVisible());
            vo.setStatus(menu.getStatus());
            map.put(menu.getId(), vo);
        }
        List<MenuTreeVO> roots = new ArrayList<>();
        Set<Long> ids = map.keySet();
        for (MenuTreeVO vo : map.values()) {
            MenuTreeVO parent = vo.getParentId() == null ? null : map.get(vo.getParentId());
            if (parent != null && ids.contains(parent.getId())) {
                parent.getChildren().add(vo);
            } else {
                roots.add(vo);
            }
        }
        sortTree(roots);
        return roots;
    }

    private void sortTree(List<MenuTreeVO> items) {
        items.sort(Comparator.comparing(item -> item.getSortOrder() == null ? 0 : item.getSortOrder()));
        for (MenuTreeVO item : items) sortTree(item.getChildren());
    }
}

package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.UserCreateRequest;
import com.pengsisi.newseventbackend.dto.UserUpdateRequest;
import com.pengsisi.newseventbackend.dto.UserVO;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.entity.ReviewRecord;
import com.pengsisi.newseventbackend.entity.SysRole;
import com.pengsisi.newseventbackend.entity.SysUser;
import com.pengsisi.newseventbackend.entity.UserFavoriteEvent;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import com.pengsisi.newseventbackend.mapper.ReviewRecordMapper;
import com.pengsisi.newseventbackend.mapper.SysRoleMapper;
import com.pengsisi.newseventbackend.mapper.SysUserMapper;
import com.pengsisi.newseventbackend.mapper.UserFavoriteEventMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final NewsMapper newsMapper;
    private final ReviewRecordMapper reviewRecordMapper;
    private final UserFavoriteEventMapper userFavoriteEventMapper;

    public List<UserVO> list(String keyword, Long roleId, Integer status) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SysUser::getUsername, kw).or().like(SysUser::getRealName, kw));
        }
        if (roleId != null) {
            wrapper.eq(SysUser::getRoleId, roleId);
        }
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        wrapper.orderByAsc(SysUser::getId);
        List<SysUser> users = sysUserMapper.selectList(wrapper);
        if (users.isEmpty()) {
            return Collections.emptyList();
        }

        List<SysRole> roles = sysRoleMapper.selectList(null);
        Map<Long, SysRole> roleMap = roles.stream()
                .collect(Collectors.toMap(SysRole::getId, Function.identity()));

        return users.stream().map(user -> {
            UserVO vo = new UserVO();
            vo.setId(user.getId());
            vo.setUsername(user.getUsername());
            vo.setRealName(user.getRealName());
            vo.setRoleId(user.getRoleId());
            vo.setStatus(user.getStatus());
            vo.setCreateTime(user.getCreateTime());

            SysRole role = roleMap.get(user.getRoleId());
            if (role != null) {
                vo.setRoleCode(role.getRoleCode());
                vo.setRoleName(role.getRoleName());
            }
            return vo;
        }).toList();
    }

    public List<SysRole> listRoles() {
        return sysRoleMapper.selectList(
                new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId)
        );
    }

    public Long create(UserCreateRequest req) {
        String username = req.getUsername().trim();
        if (sysUserMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username)
        ) > 0) {
            throw new BizException(409, "用户名已存在");
        }

        SysRole role = sysRoleMapper.selectById(req.getRoleId());
        if (role == null) {
            throw new BizException(400, "角色不存在");
        }

        if (req.getStatus() != null && req.getStatus() != 0 && req.getStatus() != 1) {
            throw new BizException(400, "状态只能是 0（禁用）或 1（启用）");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(md5(req.getPassword()));
        user.setRealName(StringUtils.hasText(req.getRealName()) ? req.getRealName().trim() : username);
        user.setRoleId(req.getRoleId());
        user.setStatus(req.getStatus() != null ? req.getStatus() : 1);
        sysUserMapper.insert(user);
        return user.getId();
    }

    public void update(Long id, UserUpdateRequest req, Long currentUserId) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        SysRole role = sysRoleMapper.selectById(req.getRoleId());
        if (role == null) {
            throw new BizException(400, "角色不存在");
        }
        if (req.getStatus() != null && req.getStatus() != 0 && req.getStatus() != 1) {
            throw new BizException(400, "状态只能是 0（禁用）或 1（启用）");
        }

        if (id.equals(currentUserId)) {
            if (req.getStatus() != null && req.getStatus() == 0) {
                throw new BizException(400, "不能禁用当前登录的管理员账号");
            }
            if (!req.getRoleId().equals(user.getRoleId())) {
                throw new BizException(400, "不能修改当前登录账号的角色");
            }
        }

        if (req.getRealName() != null) {
            user.setRealName(StringUtils.hasText(req.getRealName()) ? req.getRealName().trim() : null);
        }
        user.setRoleId(req.getRoleId());
        if (req.getStatus() != null) {
            user.setStatus(req.getStatus());
        }
        if (StringUtils.hasText(req.getPassword())) {
            if (req.getPassword().length() < 6 || req.getPassword().length() > 32) {
                throw new BizException(400, "密码长度需在 6 到 32 位之间");
            }
            user.setPassword(md5(req.getPassword()));
        }
        sysUserMapper.updateById(user);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id, Long currentUserId) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        if (id.equals(currentUserId)) {
            throw new BizException(400, "不能删除当前登录的账号");
        }
        Long newsCount = newsMapper.selectCount(
                new LambdaQueryWrapper<News>()
                        .and(w -> w.eq(News::getCreateBy, id).or().eq(News::getReviewerId, id))
        );
        if (newsCount > 0) {
            throw new BizException(409, "该用户已关联新闻数据，无法删除");
        }
        Long reviewCount = reviewRecordMapper.selectCount(
                new LambdaQueryWrapper<ReviewRecord>().eq(ReviewRecord::getReviewerId, id)
        );
        if (reviewCount > 0) {
            throw new BizException(409, "该用户存在审核记录，无法删除");
        }
        userFavoriteEventMapper.delete(
                new LambdaQueryWrapper<UserFavoriteEvent>().eq(UserFavoriteEvent::getUserId, id)
        );
        sysUserMapper.deleteById(id);
    }

    public void updateStatus(Long id, Integer status, Long currentUserId) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException(400, "状态只能是 0（禁用）或 1（启用）");
        }

        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }

        if (id.equals(currentUserId) && status == 0) {
            throw new BizException(400, "不能禁用当前登录的管理员账号");
        }

        user.setStatus(status);
        sysUserMapper.updateById(user);
    }

    private String md5(String raw) {
        return DigestUtils.md5DigestAsHex(raw.getBytes(StandardCharsets.UTF_8));
    }
}

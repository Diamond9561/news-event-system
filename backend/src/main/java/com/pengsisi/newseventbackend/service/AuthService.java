package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.common.BizException;
import com.pengsisi.newseventbackend.dto.LoginRequest;
import com.pengsisi.newseventbackend.dto.LoginResponse;
import com.pengsisi.newseventbackend.dto.RegisterRequest;
import com.pengsisi.newseventbackend.dto.UserInfoVO;
import com.pengsisi.newseventbackend.entity.SysRole;
import com.pengsisi.newseventbackend.entity.SysUser;
import com.pengsisi.newseventbackend.mapper.SysRoleMapper;
import com.pengsisi.newseventbackend.mapper.SysUserMapper;
import com.pengsisi.newseventbackend.utils.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final JwtUtils jwtUtils;
    private final OperationLogService operationLogService;
    private final LoginRecordService loginRecordService;
    private final PointsService pointsService;

    public void register(RegisterRequest request) {
        String username = request.getUsername().trim();

        SysUser exist = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username)
        );
        if (exist != null) {
            throw new BizException(409, "用户名已存在");
        }

        SysRole userRole = sysRoleMapper.selectOne(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, "USER")
        );
        if (userRole == null) {
            throw new BizException(500, "系统角色 USER 未初始化");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(md5(request.getPassword()));
        user.setRealName(StringUtils.hasText(request.getRealName()) ? request.getRealName().trim() : username);
        user.setRoleId(userRole.getId());
        user.setStatus(1);

        sysUserMapper.insert(user);
    }

    public LoginResponse login(LoginRequest request) {
        return login(request, null, null);
    }

    public LoginResponse login(LoginRequest request, String ip, String userAgent) {
        String username = request.getUsername().trim();

        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username)
        );
        if (user == null) {
            throw new BizException(400, "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            loginRecordService.record(user.getId(), user.getUsername(), ip, userAgent, "失败：账号禁用");
            throw new BizException(403, "账号已被禁用");
        }

        String inputMd5 = md5(request.getPassword());
        if (!inputMd5.equals(user.getPassword())) {
            loginRecordService.record(user.getId(), user.getUsername(), ip, userAgent, "失败：密码错误");
            throw new BizException(400, "用户名或密码错误");
        }

        SysRole role = sysRoleMapper.selectById(user.getRoleId());
        String roleCode = role != null ? role.getRoleCode() : "USER";

        String token = jwtUtils.generateToken(user.getUsername());
        operationLogService.log(user.getId(), "LOGIN", "USER", user.getId(), user.getUsername(), "用户登录系统");
        loginRecordService.record(user.getId(), user.getUsername(), ip, userAgent);
        pointsService.awardDailyLogin(user.getId());

        return new LoginResponse(
                token,
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                roleCode
        );
    }

    public UserInfoVO getCurrentUser(Long userId) {
        if (userId == null) {
            throw new BizException(401, "未登录");
        }

        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在");
        }

        SysRole role = sysRoleMapper.selectById(user.getRoleId());

        UserInfoVO vo = new UserInfoVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRoleCode(role != null ? role.getRoleCode() : "USER");
        return vo;
    }

    private String md5(String raw) {
        return DigestUtils.md5DigestAsHex(raw.getBytes(StandardCharsets.UTF_8));
    }
}

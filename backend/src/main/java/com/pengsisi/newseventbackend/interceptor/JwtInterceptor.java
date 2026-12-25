package com.pengsisi.newseventbackend.interceptor;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.entity.SysRole;
import com.pengsisi.newseventbackend.entity.SysUser;
import com.pengsisi.newseventbackend.mapper.SysRoleMapper;
import com.pengsisi.newseventbackend.mapper.SysUserMapper;
import com.pengsisi.newseventbackend.utils.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {

    private static final Pattern REVIEW_RECORD_PATH = Pattern.compile("^/api/review/records/\\d+$");

    private final JwtUtils jwtUtils;
    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String uri = request.getRequestURI();
        String method = request.getMethod();

        // 先尝试解析 token（即使公开接口，带 token 也能识别角色）
        SysUser user = null;
        String roleCode = null;

        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7).trim();
            try {
                String username = jwtUtils.getUsernameFromToken(token);
                user = sysUserMapper.selectOne(
                        new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username)
                );
                if (user != null && user.getStatus() != null && user.getStatus() == 1) {
                    SysRole role = sysRoleMapper.selectById(user.getRoleId());
                    roleCode = role != null ? role.getRoleCode() : "USER";
                    request.setAttribute("currentUserId", user.getId());
                    request.setAttribute("currentUsername", user.getUsername());
                    request.setAttribute("currentRoleCode", roleCode);
                } else {
                    user = null;
                }
            } catch (Exception ignored) {
                user = null;
            }
        }

        if (isPublicRequest(uri, method)) {
            return true;
        }

        if (user == null) {
            return writeError(response, 401, "未登录或缺少令牌");
        }

        // 用户、角色、操作日志：仅系统管理员
        if (isPath(uri, "/api/users") || isPath(uri, "/api/roles") || isPath(uri, "/api/logs")) {
            if (!"ADMIN".equals(roleCode)) {
                return writeError(response, 403, "无权限访问管理接口");
            }
        }

        // 研判统计：仅研判分析员
        if (isPath(uri, "/api/analytics")) {
            if (!"ANALYST".equals(roleCode)) {
                return writeError(response, 403, "无权限访问研判统计接口");
            }
        }

        // 采编工作台、批量导入：仅新闻编辑
        if (isPath(uri, "/api/editor")) {
            if (!"EDITOR".equals(roleCode)) {
                return writeError(response, 403, "无权限访问采编工作台接口");
            }
            return true;
        }

        // 审核接口：审核编辑可用；编辑只能查看自己的审核记录；管理员不能进入审核台或调用审核写接口
        if (isPath(uri, "/api/review")) {
            boolean isReviewer = "REVIEWER".equals(roleCode);
            boolean isEditorOwnRecords = "EDITOR".equals(roleCode)
                    && "GET".equalsIgnoreCase(method)
                    && REVIEW_RECORD_PATH.matcher(uri).matches();
            if (!isReviewer && !isEditorOwnRecords) {
                return writeError(response, 403, "无权限访问审核接口");
            }
            return true;
        }

        if (!"GET".equalsIgnoreCase(method)) {
            // 新闻、事件：仅新闻编辑可写（管理员不能直接发稿，审核编辑不能修改正文）
            if (isPath(uri, "/api/news") || isPath(uri, "/api/events")) {
                if (!"EDITOR".equals(roleCode)) {
                    return writeError(response, 403, "无权限执行该操作");
                }
            }

            // 信源、标签、分类：仅系统管理员可写
            if (isPath(uri, "/api/sources") || isPath(uri, "/api/tags") || isPath(uri, "/api/categories")) {
                if (!"ADMIN".equals(roleCode)) {
                    return writeError(response, 403, "无权限执行该操作");
                }
            }
        }

        return true;
    }

    private boolean isPath(String uri, String basePath) {
        return uri.equals(basePath) || uri.startsWith(basePath + "/");
    }

    private boolean isPublicRequest(String uri, String method) {
        if (uri.equals("/api/hello")) {
            return true;
        }
        if ("POST".equalsIgnoreCase(method)
                && (uri.equals("/api/auth/login") || uri.equals("/api/auth/register"))) {
            return true;
        }
        if ("POST".equalsIgnoreCase(method)
                && (uri.equals("/api/ai/chat") || uri.equals("/api/ai/chat/stream"))) {
            return true;
        }
        if ("GET".equalsIgnoreCase(method)) {
            if (uri.equals("/api/home/overview")
                    || uri.equals("/api/news") || uri.startsWith("/api/news/")
                    || uri.equals("/api/events") || uri.startsWith("/api/events/")
                    || uri.equals("/api/sources") || uri.startsWith("/api/sources/")
                    || uri.equals("/api/tags") || uri.startsWith("/api/tags/")
                    || uri.equals("/api/categories") || uri.startsWith("/api/categories/")
                    || uri.startsWith("/api/v14/news/")
                    || uri.matches("^/api/v14/events/\\d+/(timeline|participants)$")
                    || uri.matches("^/api/v14/attachments/\\d+/download$")
                    || uri.equals("/api/v14/announcements")
                    || uri.equals("/api/v14/banners")
                    || uri.equals("/api/v14/dicts")
                    || uri.equals("/api/v14/likes")
                    || uri.equals("/api/v14/search-history/hot")
                    || uri.equals("/api/ai/recent-citations")) {
                return true;
            }
        }
        return false;
    }

    private boolean writeError(HttpServletResponse response, int code, String message) throws IOException {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(Result.fail(code, message)));
        return false;
    }
}

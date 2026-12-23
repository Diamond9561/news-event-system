package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HelloController {

    @GetMapping("/hello")
    public String hello() {
        return "News Event Backend is running";
    }

    @GetMapping("/test/secure")
    public Result<Map<String, Object>> testSecure(HttpServletRequest request) {
        Map<String, Object> data = new HashMap<>();
        data.put("userId", request.getAttribute("currentUserId"));
        data.put("username", request.getAttribute("currentUsername"));
        data.put("roleCode", request.getAttribute("currentRoleCode"));
        return Result.success(data);
    }

    @GetMapping("/review/test")
    public Result<String> testReview() {
        return Result.success("审核接口访问成功");
    }
}
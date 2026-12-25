package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.entity.SensitiveWord;
import com.pengsisi.newseventbackend.service.SensitiveWordService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v14/sensitive-words")
@RequiredArgsConstructor
public class SensitiveWordController {
    private final SensitiveWordService wordService;
    private final SysRolePermissionService permissionService;

    @GetMapping
    public Result<List<SensitiveWord>> list(HttpServletRequest request) {
        permissionService.require(request, "sensitive:manage");
        return Result.success(wordService.listAll());
    }

    @PostMapping
    public Result<SensitiveWord> create(@RequestBody SensitiveWord word, HttpServletRequest request) {
        permissionService.require(request, "sensitive:manage");
        word.setId(null);
        word.setCreateBy((Long) request.getAttribute("currentUserId"));
        return Result.success(wordService.save(word));
    }

    @PutMapping("/{id}")
    public Result<SensitiveWord> update(@PathVariable Long id, @RequestBody SensitiveWord word,
                                        HttpServletRequest request) {
        permissionService.require(request, "sensitive:manage");
        word.setId(id);
        return Result.success(wordService.save(word));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        permissionService.require(request, "sensitive:manage");
        wordService.delete(id);
        return Result.success();
    }
}

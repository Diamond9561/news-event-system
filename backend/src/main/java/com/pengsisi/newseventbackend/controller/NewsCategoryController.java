package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.CategoryThemeVO;
import com.pengsisi.newseventbackend.dto.NewsCategorySaveRequest;
import com.pengsisi.newseventbackend.entity.NewsCategory;
import com.pengsisi.newseventbackend.service.CategoryThemeService;
import com.pengsisi.newseventbackend.service.NewsCategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class NewsCategoryController {

    private final NewsCategoryService newsCategoryService;
    private final CategoryThemeService categoryThemeService;

    @GetMapping
    public Result<List<NewsCategory>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status
    ) {
        return Result.success(newsCategoryService.list(keyword, status));
    }

    @GetMapping("/{id}/theme")
    public Result<CategoryThemeVO> theme(@PathVariable Long id) {
        return Result.success(categoryThemeService.theme(id));
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody NewsCategorySaveRequest req) {
        return Result.success(newsCategoryService.create(req));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody NewsCategorySaveRequest req) {
        newsCategoryService.update(id, req);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        newsCategoryService.delete(id);
        return Result.success();
    }
}

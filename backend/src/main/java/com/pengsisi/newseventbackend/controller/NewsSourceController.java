package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.NewsSourceSaveRequest;
import com.pengsisi.newseventbackend.entity.NewsSource;
import com.pengsisi.newseventbackend.service.NewsSourceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sources")
@RequiredArgsConstructor
public class NewsSourceController {

    private final NewsSourceService newsSourceService;

    @GetMapping
    public Result<List<NewsSource>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status
    ) {
        return Result.success(newsSourceService.list(keyword, status));
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody NewsSourceSaveRequest req) {
        return Result.success(newsSourceService.create(req));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody NewsSourceSaveRequest req) {
        newsSourceService.update(id, req);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        newsSourceService.delete(id);
        return Result.success();
    }
}
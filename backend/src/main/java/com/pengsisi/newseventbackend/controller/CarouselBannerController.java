package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.entity.CarouselBanner;
import com.pengsisi.newseventbackend.service.CarouselBannerService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v14/banners")
@RequiredArgsConstructor
public class CarouselBannerController {
    private final CarouselBannerService bannerService;
    private final SysRolePermissionService permissionService;

    @GetMapping
    public Result<List<CarouselBanner>> active(@RequestParam(defaultValue = "8") int limit) {
        return Result.success(bannerService.listActive(limit));
    }

    @GetMapping("/manage")
    public Result<List<CarouselBanner>> manage(HttpServletRequest request) {
        permissionService.require(request, "banner:manage");
        return Result.success(bannerService.listAll());
    }

    @PostMapping
    public Result<CarouselBanner> create(@RequestBody CarouselBanner banner, HttpServletRequest request) {
        permissionService.require(request, "banner:manage");
        banner.setId(null);
        return Result.success(bannerService.save(banner, (Long) request.getAttribute("currentUserId")));
    }

    @PutMapping("/{id}")
    public Result<CarouselBanner> update(@PathVariable Long id, @RequestBody CarouselBanner banner,
                                         HttpServletRequest request) {
        permissionService.require(request, "banner:manage");
        banner.setId(id);
        return Result.success(bannerService.save(banner, (Long) request.getAttribute("currentUserId")));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        permissionService.require(request, "banner:manage");
        bannerService.delete(id);
        return Result.success();
    }
}

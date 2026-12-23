package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.entity.Event;
import com.pengsisi.newseventbackend.service.FavoriteService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;

    @PostMapping("/{eventId}")
    public Result<Void> add(@PathVariable Long eventId, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        favoriteService.add(userId, eventId);
        return Result.success();
    }

    @DeleteMapping("/{eventId}")
    public Result<Void> remove(@PathVariable Long eventId, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        favoriteService.remove(userId, eventId);
        return Result.success();
    }

    @GetMapping("/my")
    public Result<List<Event>> myFavorites(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return Result.success(favoriteService.myFavorites(userId));
    }

    @GetMapping("/check/{eventId}")
    public Result<Boolean> check(@PathVariable Long eventId, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return Result.success(favoriteService.isFavorite(userId, eventId));
    }
}
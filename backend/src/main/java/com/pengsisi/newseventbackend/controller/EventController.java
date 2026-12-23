package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.dto.EventDetailVO;
import com.pengsisi.newseventbackend.dto.EventSaveRequest;
import com.pengsisi.newseventbackend.entity.Event;
import com.pengsisi.newseventbackend.service.EventService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    @GetMapping
    public Result<List<Event>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String focusLevel
    ) {
        return Result.success(eventService.list(keyword, region, status, eventType, focusLevel));
    }

    @GetMapping("/{id}")
    public Result<EventDetailVO> detail(@PathVariable Long id, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return Result.success(eventService.detail(id, userId));
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody EventSaveRequest req) {
        return Result.success(eventService.create(req));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody EventSaveRequest req) {
        eventService.update(id, req);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        eventService.delete(id);
        return Result.success();
    }
}
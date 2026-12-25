package com.pengsisi.newseventbackend.controller;

import com.pengsisi.newseventbackend.common.Result;
import com.pengsisi.newseventbackend.entity.SysDict;
import com.pengsisi.newseventbackend.service.DictService;
import com.pengsisi.newseventbackend.service.SysRolePermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v14/dicts")
@RequiredArgsConstructor
public class SysDictController {
    private final DictService dictService;
    private final SysRolePermissionService permissionService;

    @GetMapping
    public Result<List<SysDict>> list(@RequestParam(required = false) String type,
                                      @RequestParam(defaultValue = "false") boolean all) {
        return Result.success(all ? dictService.listAll(type) : dictService.list(type));
    }

    @PostMapping
    public Result<SysDict> create(@RequestBody SysDict dict, HttpServletRequest request) {
        permissionService.require(request, "dict:manage");
        dict.setId(null);
        return Result.success(dictService.save(dict));
    }

    @PutMapping("/{id}")
    public Result<SysDict> update(@PathVariable Long id, @RequestBody SysDict dict, HttpServletRequest request) {
        permissionService.require(request, "dict:manage");
        dict.setId(id);
        return Result.success(dictService.save(dict));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        permissionService.require(request, "dict:manage");
        dictService.delete(id);
        return Result.success();
    }
}

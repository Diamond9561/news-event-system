package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.entity.SysAnnouncement;
import com.pengsisi.newseventbackend.entity.SysUser;
import com.pengsisi.newseventbackend.mapper.SysAnnouncementMapper;
import com.pengsisi.newseventbackend.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AnnouncementService {
    private final SysAnnouncementMapper announcementMapper;
    private final SysUserMapper sysUserMapper;

    public List<SysAnnouncement> listActive(int limit) {
        LocalDateTime now = LocalDateTime.now();
        return announcementMapper.selectList(
                new LambdaQueryWrapper<SysAnnouncement>()
                        .eq(SysAnnouncement::getStatus, 1)
                        .le(SysAnnouncement::getPublishTime, now)
                        .and(w -> w.isNull(SysAnnouncement::getExpireTime).or().gt(SysAnnouncement::getExpireTime, now))
                        .orderByDesc(SysAnnouncement::getPublishTime)
                        .last("LIMIT " + Math.max(1, Math.min(limit, 50)))
        ).stream().map(this::enrich).toList();
    }

    public List<SysAnnouncement> listAll() {
        return announcementMapper.selectList(
                new LambdaQueryWrapper<SysAnnouncement>()
                        .orderByDesc(SysAnnouncement::getPublishTime)
                        .orderByDesc(SysAnnouncement::getId)
        ).stream().map(this::enrich).toList();
    }

    public SysAnnouncement save(SysAnnouncement item, Long userId) {
        if (item.getStatus() == null) item.setStatus(2);
        if (item.getPublishTime() == null && item.getStatus() == 1) item.setPublishTime(LocalDateTime.now());
        if (item.getId() == null) {
            item.setCreateBy(userId);
            announcementMapper.insert(item);
        } else {
            announcementMapper.updateById(item);
        }
        return enrich(item);
    }

    public void delete(Long id) {
        announcementMapper.deleteById(id);
    }

    private SysAnnouncement enrich(SysAnnouncement item) {
        if (item.getCreateBy() != null) {
            SysUser user = sysUserMapper.selectById(item.getCreateBy());
            if (user != null) {
                item.setPublisherName(StringUtils.hasText(user.getRealName()) ? user.getRealName() : user.getUsername());
                item.setPublisherDepartment(StringUtils.hasText(user.getDepartment()) ? user.getDepartment() : "系统管理部");
            }
        }
        if (!StringUtils.hasText(item.getPublisherName())) item.setPublisherName("系统管理员");
        if (!StringUtils.hasText(item.getPublisherDepartment())) item.setPublisherDepartment("系统管理部");
        return item;
    }
}

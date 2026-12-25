package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.entity.SysAnnouncement;
import com.pengsisi.newseventbackend.mapper.SysAnnouncementMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AnnouncementService {
    private final SysAnnouncementMapper announcementMapper;

    public List<SysAnnouncement> listActive(int limit) {
        LocalDateTime now = LocalDateTime.now();
        return announcementMapper.selectList(
                new LambdaQueryWrapper<SysAnnouncement>()
                        .eq(SysAnnouncement::getStatus, 1)
                        .le(SysAnnouncement::getPublishTime, now)
                        .and(w -> w.isNull(SysAnnouncement::getExpireTime).or().gt(SysAnnouncement::getExpireTime, now))
                        .orderByDesc(SysAnnouncement::getPublishTime)
                        .last("LIMIT " + Math.max(1, Math.min(limit, 50)))
        );
    }

    public List<SysAnnouncement> listAll() {
        return announcementMapper.selectList(
                new LambdaQueryWrapper<SysAnnouncement>()
                        .orderByDesc(SysAnnouncement::getPublishTime)
                        .orderByDesc(SysAnnouncement::getId)
        );
    }

    public SysAnnouncement save(SysAnnouncement item, Long userId) {
        if (item.getId() == null) {
            item.setCreateBy(userId);
            announcementMapper.insert(item);
        } else {
            announcementMapper.updateById(item);
        }
        return item;
    }

    public void delete(Long id) {
        announcementMapper.deleteById(id);
    }
}

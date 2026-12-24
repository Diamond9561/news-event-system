package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.dto.LoginRecordVO;
import com.pengsisi.newseventbackend.entity.SysLoginRecord;
import com.pengsisi.newseventbackend.mapper.SysLoginRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LoginRecordService {

    private final SysLoginRecordMapper sysLoginRecordMapper;

    public void record(Long userId, String username, String ip, String userAgent) {
        record(userId, username, ip, userAgent, "成功");
    }

    public void record(Long userId, String username, String ip, String userAgent, String result) {
        if (userId == null || !StringUtils.hasText(username)) {
            return;
        }
        SysLoginRecord record = new SysLoginRecord();
        record.setUserId(userId);
        record.setUsername(username);
        record.setLoginTime(LocalDateTime.now());
        record.setIp(ip);
        record.setUserAgent(userAgent != null && userAgent.length() > 500 ? userAgent.substring(0, 500) : userAgent);
        record.setResult(StringUtils.hasText(result) ? result : "成功");
        sysLoginRecordMapper.insert(record);
    }

    public LocalDateTime latestTime(Long userId) {
        if (userId == null) {
            return null;
        }
        SysLoginRecord latest = sysLoginRecordMapper.selectOne(
                new LambdaQueryWrapper<SysLoginRecord>()
                        .eq(SysLoginRecord::getUserId, userId)
                        .orderByDesc(SysLoginRecord::getLoginTime)
                        .orderByDesc(SysLoginRecord::getId)
                        .last("LIMIT 1")
        );
        return latest != null ? latest.getLoginTime() : null;
    }

    public List<LoginRecordVO> recent(Long userId) {
        return sysLoginRecordMapper.selectList(
                        new LambdaQueryWrapper<SysLoginRecord>()
                                .eq(SysLoginRecord::getUserId, userId)
                                .orderByDesc(SysLoginRecord::getLoginTime)
                                .orderByDesc(SysLoginRecord::getId)
                                .last("LIMIT 10")
                ).stream()
                .map(record -> {
                    LoginRecordVO vo = new LoginRecordVO();
                    vo.setId(record.getId());
                    vo.setUsername(record.getUsername());
                    vo.setIp(record.getIp());
                    vo.setUserAgent(record.getUserAgent());
                    vo.setResult(record.getResult());
                    vo.setLoginTime(record.getLoginTime());
                    return vo;
                })
                .toList();
    }
}

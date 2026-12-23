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
        if (userId == null || !StringUtils.hasText(username)) {
            return;
        }
        SysLoginRecord record = new SysLoginRecord();
        record.setUserId(userId);
        record.setUsername(username);
        record.setLoginTime(LocalDateTime.now());
        record.setIp(ip);
        record.setUserAgent(userAgent != null && userAgent.length() > 500 ? userAgent.substring(0, 500) : userAgent);
        sysLoginRecordMapper.insert(record);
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
                    vo.setLoginTime(record.getLoginTime());
                    return vo;
                })
                .toList();
    }
}

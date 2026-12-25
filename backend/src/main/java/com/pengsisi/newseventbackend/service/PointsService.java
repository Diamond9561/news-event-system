package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.dto.PointsSummaryVO;
import com.pengsisi.newseventbackend.entity.PointsRecord;
import com.pengsisi.newseventbackend.entity.UserPoints;
import com.pengsisi.newseventbackend.mapper.UserPointsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PointsService {

    private final UserPointsMapper userPointsMapper;
    private final PointsRecordService pointsRecordService;

    public PointsSummaryVO summary(Long userId) {
        UserPoints account = ensureAccount(userId);
        List<PointsRecord> records = pointsRecordService.listByUser(userId, 50);
        if (!records.isEmpty() && records.get(0).getBalanceAfter() != null
                && !records.get(0).getBalanceAfter().equals(account.getTotalPoints())) {
            account.setTotalPoints(records.get(0).getBalanceAfter());
            account.setLevel(levelOf(account.getTotalPoints()));
            userPointsMapper.updateById(account);
        }
        PointsSummaryVO vo = new PointsSummaryVO();
        vo.setUserId(userId);
        vo.setTotalPoints(account.getTotalPoints());
        vo.setLevel(account.getLevel());
        vo.setNextLevelPoints(nextLevelPoints(account.getTotalPoints()));
        vo.setRecords(records);
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public UserPoints award(Long userId, int points, String reasonType, String reasonDesc, String bizType, Long bizId) {
        if (userId == null || points == 0) {
            return null;
        }
        UserPoints account = ensureAccount(userId);
        int balance = Math.max(0, (account.getTotalPoints() == null ? 0 : account.getTotalPoints()) + points);
        account.setTotalPoints(balance);
        account.setLevel(levelOf(balance));
        userPointsMapper.updateById(account);

        PointsRecord record = new PointsRecord();
        record.setUserId(userId);
        record.setChangePoints(points);
        record.setReasonType(reasonType);
        record.setReasonDesc(reasonDesc);
        record.setBizType(bizType);
        record.setBizId(bizId);
        record.setBalanceAfter(balance);
        pointsRecordService.insert(record);
        return account;
    }

    @Transactional(rollbackFor = Exception.class)
    public void awardDailyLogin(Long userId) {
        if (userId == null || pointsRecordService.hasLoginRecordToday(userId)) {
            return;
        }
        award(userId, 5, "LOGIN", "每日登录奖励", "LOGIN", null);
    }

    public void awardOnce(Long userId, int points, String reasonType, String reasonDesc, String bizType, Long bizId) {
        if (!pointsRecordService.hasReasonForTarget(userId, reasonType, bizType, bizId)) {
            award(userId, points, reasonType, reasonDesc, bizType, bizId);
        }
    }

    public List<PointsRecord> records(Long userId) {
        return pointsRecordService.listByUser(userId, 100);
    }

    private UserPoints ensureAccount(Long userId) {
        UserPoints account = userPointsMapper.selectOne(
                new LambdaQueryWrapper<UserPoints>().eq(UserPoints::getUserId, userId)
        );
        if (account == null) {
            account = new UserPoints();
            account.setUserId(userId);
            account.setTotalPoints(0);
            account.setLevel(levelOf(0));
            userPointsMapper.insert(account);
        }
        return account;
    }

    private String levelOf(int points) {
        if (points >= 150) return "领军用户";
        if (points >= 100) return "核心成员";
        if (points >= 60) return "资深读者";
        if (points >= 30) return "活跃读者";
        return "新锐读者";
    }

    private int nextLevelPoints(int points) {
        if (points < 30) return 30;
        if (points < 60) return 60;
        if (points < 100) return 100;
        if (points < 150) return 150;
        return 0;
    }
}

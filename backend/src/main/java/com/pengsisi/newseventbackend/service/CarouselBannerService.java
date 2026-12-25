package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.entity.CarouselBanner;
import com.pengsisi.newseventbackend.mapper.CarouselBannerMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CarouselBannerService {
    private final CarouselBannerMapper bannerMapper;

    public List<CarouselBanner> listActive(int limit) {
        LocalDateTime now = LocalDateTime.now();
        return bannerMapper.selectList(
                new LambdaQueryWrapper<CarouselBanner>()
                        .eq(CarouselBanner::getStatus, 1)
                        .and(w -> w.isNull(CarouselBanner::getStartTime).or().le(CarouselBanner::getStartTime, now))
                        .and(w -> w.isNull(CarouselBanner::getEndTime).or().gt(CarouselBanner::getEndTime, now))
                        .orderByAsc(CarouselBanner::getSortOrder)
                        .orderByDesc(CarouselBanner::getId)
                        .last("LIMIT " + Math.max(1, Math.min(limit, 20)))
        );
    }

    public List<CarouselBanner> listAll() {
        return bannerMapper.selectList(
                new LambdaQueryWrapper<CarouselBanner>().orderByAsc(CarouselBanner::getSortOrder)
        );
    }

    public CarouselBanner save(CarouselBanner banner, Long userId) {
        if (!StringUtils.hasText(banner.getTitle()) || !StringUtils.hasText(banner.getImageUrl())) {
            throw new com.pengsisi.newseventbackend.common.BizException(400, "轮播标题和图片不能为空");
        }
        if (banner.getId() == null) {
            banner.setCreateBy(userId);
            bannerMapper.insert(banner);
        } else {
            bannerMapper.updateById(banner);
        }
        return banner;
    }

    public void delete(Long id) {
        bannerMapper.deleteById(id);
    }
}

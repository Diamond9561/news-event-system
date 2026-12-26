package com.pengsisi.newseventbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pengsisi.newseventbackend.entity.CarouselBanner;
import com.pengsisi.newseventbackend.entity.News;
import com.pengsisi.newseventbackend.mapper.CarouselBannerMapper;
import com.pengsisi.newseventbackend.mapper.NewsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CarouselBannerService {
    private final CarouselBannerMapper bannerMapper;
    private final NewsMapper newsMapper;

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
        if (banner.getNewsId() == null) {
            throw new com.pengsisi.newseventbackend.common.BizException(400, "轮播必须关联新闻");
        }
        News linked = newsMapper.selectById(banner.getNewsId());
        if (linked == null || !"published".equals(linked.getStatus())) {
            throw new com.pengsisi.newseventbackend.common.BizException(400, "轮播关联新闻不存在或尚未发布");
        }
        if (!StringUtils.hasText(linked.getCoverImage())) {
            throw new com.pengsisi.newseventbackend.common.BizException(400, "关联新闻缺少封面图");
        }
        banner.setTitle(linked.getTitle());
        banner.setImageUrl(linked.getCoverImage());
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

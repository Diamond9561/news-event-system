package com.pengsisi.newseventbackend.dto;

import com.pengsisi.newseventbackend.entity.PointsRecord;
import lombok.Data;

import java.util.List;

@Data
public class PointsSummaryVO {
    private Long userId;
    private Integer totalPoints;
    private String level;
    private Integer nextLevelPoints;
    private List<PointsRecord> records;
}

package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.List;

@Data
public class AiKeyPointsResponse {
    private List<String> keyPoints;
    private String mode;
    private String model;
    private String disclaimer = "AI 生成，请人工核实";
}

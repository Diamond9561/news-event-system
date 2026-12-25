package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AiReviewAssistResponse {
    private String riskLevel;
    private List<String> sensitiveWords = new ArrayList<>();
    private String consistency;
    private List<String> doubts = new ArrayList<>();
    private String suggestion;
    private String suggestedComment;
    private String mode;
    private String model;
    private String disclaimer = "AI 生成，请人工核实";
}

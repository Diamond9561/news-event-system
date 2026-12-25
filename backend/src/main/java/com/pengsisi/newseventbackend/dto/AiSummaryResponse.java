package com.pengsisi.newseventbackend.dto;

import lombok.Data;

@Data
public class AiSummaryResponse {
    private String summary;
    private String mode;
    private String model;
    private String disclaimer = "AI 生成，请人工核实";
}

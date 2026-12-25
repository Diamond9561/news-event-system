package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.List;

@Data
public class AiEventReportResponse {
    private Long eventId;
    private String eventName;
    private String background;
    private String progress;
    private String positions;
    private String impact;
    private String trend;
    private List<AiChatResponse.Citation> citations;
    private String markdown;
    private String mode;
    private String model;
    private String disclaimer = "AI 生成，请人工核实";
}

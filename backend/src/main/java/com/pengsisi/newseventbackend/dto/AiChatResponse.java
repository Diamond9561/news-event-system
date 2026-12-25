package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AiChatResponse {
    private Long sessionId;
    private Long messageId;
    private String answer;
    private List<Citation> citations = new ArrayList<>();
    private List<ChartItem> chart = new ArrayList<>();
    private String mode;
    private String model;
    private boolean noRelevantNews;
    private String disclaimer = "AI 生成，请人工核实";

    @Data
    public static class Citation {
        private Long id;
        private String title;
        private String summary;
        private String coverImage;
        private String sourceName;
        private String publishTime;

        public Citation() {
        }

        public Citation(Long id, String title, String summary, String coverImage, String sourceName, String publishTime) {
            this.id = id;
            this.title = title;
            this.summary = summary;
            this.coverImage = coverImage;
            this.sourceName = sourceName;
            this.publishTime = publishTime;
        }
    }

    @Data
    public static class ChartItem {
        private String name;
        private Long value;

        public ChartItem() {
        }

        public ChartItem(String name, Long value) {
            this.name = name;
            this.value = value;
        }
    }
}

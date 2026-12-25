package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.List;

@Data
public class AiRecommendResponse {
    private Long categoryId;
    private String categoryName;
    private List<TagRecommendation> tags;
    private String reason;
    private String mode;
    private String model;
    private String disclaimer = "AI 生成，请人工核实";

    @Data
    public static class TagRecommendation {
        private Long tagId;
        private String tagName;
        private String reason;

        public TagRecommendation() {
        }

        public TagRecommendation(Long tagId, String tagName, String reason) {
            this.tagId = tagId;
            this.tagName = tagName;
            this.reason = reason;
        }
    }
}

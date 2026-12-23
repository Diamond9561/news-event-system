package com.pengsisi.newseventbackend.dto;

import lombok.Data;

@Data
public class EditorStatsVO {

    private Long draftCount;
    private Long pendingCount;
    private Long rejectedCount;
    private Long publishedCount;
    private Long offlineCount;
}

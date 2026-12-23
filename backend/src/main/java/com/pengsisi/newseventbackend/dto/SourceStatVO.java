package com.pengsisi.newseventbackend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SourceStatVO {

    private Long sourceId;
    private String sourceName;
    private Long count;
}

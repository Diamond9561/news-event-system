package com.pengsisi.newseventbackend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TagHeatVO {

    private Long id;
    private String tagName;
    private Long count;
}

package com.pengsisi.newseventbackend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NewsTrendVO {

    private String date;
    private Long count;
}

package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.List;

@Data
public class EditorWorksVO {

    private List<EditorWorkVO> draft;
    private List<EditorWorkVO> pending;
    private List<EditorWorkVO> rejected;
    private List<EditorWorkVO> published;
}

package com.pengsisi.newseventbackend.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class MenuTreeVO {
    private Long id;
    private Long parentId;
    private String menuCode;
    private String menuName;
    private String menuPath;
    private String menuIcon;
    private String menuType;
    private String permissionCode;
    private Integer sortOrder;
    private Integer visible;
    private Integer status;
    private List<MenuTreeVO> children = new ArrayList<>();
}

package com.example.admin.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PermissionDTO {
    private Long id;
    private Long parentId;

    @NotBlank(message = "Permission code is required")
    private String code;

    @NotBlank(message = "Permission name is required")
    private String name;

    private String type;
    private String path;
    private String component;
    private String icon;
    private Integer sort;
}

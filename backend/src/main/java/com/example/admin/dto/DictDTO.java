package com.example.admin.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DictDTO {
    private Long id;

    @NotBlank(message = "Dict type is required")
    private String type;

    @NotBlank(message = "Dict code is required")
    private String code;

    @NotBlank(message = "Dict label is required")
    private String label;

    private String value;
    private Integer sort;
    private Integer status;
    private String remark;
}

package com.example.admin.dto;

import lombok.Data;
import java.util.List;

@Data
public class RecommendDTO {
    private Long userId;
    private List<Long> activityIds;
    private String recommendType;
    private Integer limit;
}

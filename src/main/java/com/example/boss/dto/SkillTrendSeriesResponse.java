package com.example.boss.dto;

import com.example.boss.enums.SkillCategory;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response series for one skill trend chart line.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SkillTrendSeriesResponse {

    private String skillName;

    private String normalizedName;

    private SkillCategory category;

    private List<SkillTrendPointResponse> points;
}

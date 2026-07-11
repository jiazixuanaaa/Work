package com.example.boss.dto;

import com.example.boss.enums.TaskStatus;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Dashboard overview response payload.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class DashboardOverviewResponse {

    private Integer todayJobCount;

    private Integer todaySnapshotCount;

    private Integer skillCount;

    private Integer highPriorityRecommendationCount;

    private TaskStatus latestTaskStatus;

    private List<SkillRankingItemResponse> topSkills;
}

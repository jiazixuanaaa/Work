package com.example.boss.service;

import com.example.boss.entity.DailySkillStatEntity;
import java.time.LocalDate;
import java.util.List;

/**
 * Service for aggregating extracted job skills into daily market statistics.
 */
public interface SkillStatisticService {

    /**
     * Generates daily statistics for one date, direction, and platform scope.
     *
     * @param statDate statistic date
     * @param directionId direction id
     * @param platformId platform id, 0 means all platforms
     * @return generated statistic rows
     */
    List<DailySkillStatEntity> generateDailyStats(LocalDate statDate, Long directionId, Long platformId);
}

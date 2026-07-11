package com.example.boss.scheduler;

import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.JobPlatformEntity;
import com.example.boss.repository.DirectionRepository;
import com.example.boss.repository.PlatformRepository;
import com.example.boss.service.SkillStatisticService;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled job that aggregates daily extracted skills into market statistics.
 */
@Component
public class SkillStatisticScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(SkillStatisticScheduler.class);

    private static final Long ALL_PLATFORM_ID = 0L;

    private final DirectionRepository directionRepository;

    private final PlatformRepository platformRepository;

    private final SkillStatisticService skillStatisticService;

    private final ZoneId zoneId;

    /**
     * Creates the skill statistic scheduler.
     *
     * @param directionRepository direction repository
     * @param platformRepository platform repository
     * @param skillStatisticService skill statistic service
     * @param timeZone configured application time zone
     */
    public SkillStatisticScheduler(DirectionRepository directionRepository,
                                   PlatformRepository platformRepository,
                                   SkillStatisticService skillStatisticService,
                                   @Value("${app.time-zone:Asia/Shanghai}") String timeZone) {
        this.directionRepository = directionRepository;
        this.platformRepository = platformRepository;
        this.skillStatisticService = skillStatisticService;
        this.zoneId = ZoneId.of(timeZone);
    }

    /**
     * Generates statistics for the current application date.
     *
     * @return number of direction-platform scopes attempted
     */
    @Scheduled(cron = "${app.skill-statistic.daily-cron:0 0 22 * * ?}", zone = "${app.time-zone:Asia/Shanghai}")
    public int generateTodayStats() {
        return generateStatsForDate(LocalDate.now(zoneId));
    }

    /**
     * Generates all-platform and platform-specific statistics for one date.
     *
     * @param statDate statistic date
     * @return number of direction-platform scopes attempted
     */
    public int generateStatsForDate(LocalDate statDate) {
        List<JobDirectionEntity> directions = directionRepository.listAll().stream()
                .filter(direction -> Boolean.TRUE.equals(direction.getEnabled()))
                .toList();
        List<JobPlatformEntity> platforms = platformRepository.listAll().stream()
                .filter(platform -> Boolean.TRUE.equals(platform.getEnabled()))
                .toList();
        int attemptedCount = 0;
        for (JobDirectionEntity direction : directions) {
            attemptedCount += generateOneScope(statDate, direction.getId(), ALL_PLATFORM_ID);
            for (JobPlatformEntity platform : platforms) {
                attemptedCount += generateOneScope(statDate, direction.getId(), platform.getId());
            }
        }
        if (attemptedCount > 0) {
            LOGGER.info("Skill statistic scheduler generated {} scopes for {}", attemptedCount, statDate);
        }
        return attemptedCount;
    }

    private int generateOneScope(LocalDate statDate, Long directionId, Long platformId) {
        try {
            skillStatisticService.generateDailyStats(statDate, directionId, platformId);
            return 1;
        } catch (RuntimeException exception) {
            LOGGER.warn("Skill statistic scheduler failed for date {}, direction {}, platform {}",
                    statDate,
                    directionId,
                    platformId,
                    exception);
            return 1;
        }
    }
}

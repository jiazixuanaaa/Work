package com.example.boss.scheduler;

import com.example.boss.entity.SkillExtractionTaskEntity;
import com.example.boss.enums.SkillExtractionTaskStatus;
import com.example.boss.service.SkillExtractionService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled job that processes recent job snapshots through AI skill extraction.
 */
@Component
public class SkillExtractionScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(SkillExtractionScheduler.class);

    private final SkillExtractionService skillExtractionService;

    private final int batchSize;

    /**
     * Creates the skill extraction scheduler.
     *
     * @param skillExtractionService extraction service
     * @param batchSize snapshot candidate batch size
     */
    public SkillExtractionScheduler(SkillExtractionService skillExtractionService,
                                    @Value("${app.skill-extraction.batch-size:50}") int batchSize) {
        this.skillExtractionService = skillExtractionService;
        this.batchSize = batchSize;
    }

    /**
     * Processes recent snapshot candidates. Successful tasks and failures are both counted as processed attempts.
     *
     * @return number of snapshot candidates attempted
     */
    @Scheduled(
            fixedDelayString = "${app.skill-extraction.fixed-delay-ms:600000}",
            initialDelayString = "${app.skill-extraction.initial-delay-ms:60000}")
    public int processPendingSnapshots() {
        List<Long> snapshotIds = skillExtractionService.listPendingSnapshotIds(batchSize);
        int attemptedCount = 0;
        int successCount = 0;
        for (Long snapshotId : snapshotIds) {
            try {
                SkillExtractionTaskEntity task = skillExtractionService.extractSnapshot(snapshotId);
                attemptedCount++;
                if (SkillExtractionTaskStatus.SUCCESS.name().equals(task.getStatus())) {
                    successCount++;
                }
            } catch (RuntimeException exception) {
                attemptedCount++;
                LOGGER.warn("Skill extraction scheduler failed for snapshot {}", snapshotId, exception);
            }
        }
        if (attemptedCount > 0) {
            LOGGER.info("Skill extraction scheduler processed {} snapshots, {} successful", attemptedCount, successCount);
        }
        return attemptedCount;
    }
}

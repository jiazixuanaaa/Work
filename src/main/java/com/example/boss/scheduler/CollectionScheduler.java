package com.example.boss.scheduler;

import com.example.boss.dto.CollectionTaskDetailResponse;
import com.example.boss.service.CollectionTaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled job that creates and executes daily collection tasks.
 */
@Component
public class CollectionScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(CollectionScheduler.class);

    private final CollectionTaskService collectionTaskService;

    private final int targetLimit;

    /**
     * Creates the collection scheduler.
     *
     * @param collectionTaskService collection task service
     * @param targetLimit target job count limit for each run
     */
    public CollectionScheduler(CollectionTaskService collectionTaskService,
                               @Value("${app.collector.target-limit:300}") int targetLimit) {
        this.collectionTaskService = collectionTaskService;
        this.targetLimit = targetLimit;
    }

    /**
     * Creates and executes today's scheduled collection task.
     *
     * @return created task detail
     */
    @Scheduled(cron = "${app.collector.daily-cron:0 0 8 * * ?}", zone = "${app.time-zone:Asia/Shanghai}")
    public CollectionTaskDetailResponse runDailyCollection() {
        int safeTargetLimit = Math.max(targetLimit, 1);
        CollectionTaskDetailResponse response = collectionTaskService.createScheduled(safeTargetLimit);
        LOGGER.info("Daily collection scheduler created task {}, status {}, fetched {}, saved {}",
                response.getTaskNo(),
                response.getStatus(),
                response.getTotalFetched(),
                response.getTotalSaved());
        return response;
    }
}

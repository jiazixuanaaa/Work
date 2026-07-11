package com.example.boss.service;

import com.example.boss.domain.CollectedJobItem;
import java.time.LocalDate;
import java.util.List;

/**
 * Service for persisting collected job items into normalized job and snapshot tables.
 */
public interface CollectedJobPersistenceService {

    /**
     * Saves collected job items for one collection task run.
     *
     * @param platformId platform id
     * @param directionId direction id
     * @param taskRunId collection task run id
     * @param snapshotDate snapshot date
     * @param items collected job items
     * @return newly inserted snapshot count
     */
    int saveCollectedJobs(Long platformId,
                          Long directionId,
                          Long taskRunId,
                          LocalDate snapshotDate,
                          List<CollectedJobItem> items);
}

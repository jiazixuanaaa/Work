package com.example.boss.service;

import com.example.boss.entity.SkillExtractionTaskEntity;
import java.util.List;

/**
 * Service for extracting structured skills from collected job snapshots.
 */
public interface SkillExtractionService {

    /**
     * Queues one snapshot for later skill extraction without calling the LLM immediately.
     *
     * @param snapshotId job snapshot id
     * @return queued extraction task
     */
    SkillExtractionTaskEntity queueSnapshot(Long snapshotId);

    /**
     * Lists snapshot ids that still need extraction for the current LLM model and prompt version.
     *
     * @param limit maximum candidate count
     * @return extraction candidate snapshot ids
     */
    List<Long> listPendingSnapshotIds(int limit);

    /**
     * Extracts skills for one snapshot and records task status.
     *
     * @param snapshotId job snapshot id
     * @return extraction task after processing
     */
    SkillExtractionTaskEntity extractSnapshot(Long snapshotId);
}

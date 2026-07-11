package com.example.boss.collector;

import com.example.boss.domain.CollectionContext;
import com.example.boss.domain.CollectionResult;

/**
 * Unified collector contract for one recruiting platform and one search condition.
 */
public interface JobPlatformCollector {

    /**
     * Returns the platform code matching job_platform.code.
     *
     * @return platform code
     */
    String platformCode();

    /**
     * Collects job items for one task run and search condition.
     *
     * @param context collection context
     * @return collection result
     */
    CollectionResult collect(CollectionContext context);
}

package com.example.boss.collector;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Registry that resolves platform collectors by platform code.
 */
@Component
public class JobPlatformCollectorRegistry {

    private final Map<String, JobPlatformCollector> collectorMap;

    /**
     * Creates the collector registry.
     *
     * @param collectors platform collector beans
     */
    public JobPlatformCollectorRegistry(List<JobPlatformCollector> collectors) {
        this.collectorMap = collectors.stream()
                .collect(Collectors.toMap(JobPlatformCollector::platformCode, Function.identity()));
    }

    /**
     * Returns the collector for one platform code.
     *
     * @param platformCode platform code
     * @return collector, or null when no implementation exists
     */
    public JobPlatformCollector get(String platformCode) {
        return collectorMap.get(platformCode);
    }
}

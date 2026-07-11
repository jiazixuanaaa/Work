package com.example.boss.domain;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for cross-page collected-job deduplication and target limiting.
 */
class CollectedJobAccumulatorTests {

    /**
     * Verifies first-seen order is retained while duplicate platform job IDs are ignored.
     */
    @Test
    void addAllDeduplicatesAcrossPagesAndStopsAtTarget() {
        CollectedJobAccumulator accumulator = new CollectedJobAccumulator(3);

        assertThat(accumulator.addAll(List.of(job("a"), job("b")))).isEqualTo(2);
        assertThat(accumulator.addAll(List.of(job("b"), job("c"), job("d")))).isEqualTo(1);

        assertThat(accumulator.isFull()).isTrue();
        assertThat(accumulator.remainingCapacity()).isZero();
        assertThat(accumulator.items())
                .extracting(CollectedJobItem::getPlatformJobId)
                .containsExactly("a", "b", "c");
    }

    /**
     * Verifies URL and content hash provide deterministic fallback identities.
     */
    @Test
    void addAllUsesStableFallbackIdentityAndSkipsUnidentifiableItems() {
        CollectedJobItem urlItem = CollectedJobItem.builder().detailUrl("https://example.test/jobs/1").build();
        CollectedJobItem duplicateUrlItem = CollectedJobItem.builder().detailUrl("https://example.test/jobs/1").build();
        CollectedJobItem hashItem = CollectedJobItem.builder().contentHash("hash-2").build();
        CollectedJobItem unidentifiedItem = CollectedJobItem.builder().title("No identity").build();
        CollectedJobAccumulator accumulator = new CollectedJobAccumulator(10);

        int addedCount = accumulator.addAll(List.of(urlItem, duplicateUrlItem, hashItem, unidentifiedItem));

        assertThat(addedCount).isEqualTo(2);
        assertThat(accumulator.size()).isEqualTo(2);
    }

    private CollectedJobItem job(String platformJobId) {
        return CollectedJobItem.builder()
                .platformJobId(platformJobId)
                .title("Job " + platformJobId)
                .build();
    }
}

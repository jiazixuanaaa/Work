package com.example.boss.domain;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.util.StringUtils;

/**
 * Preserves collection order while deduplicating jobs across pages up to one target limit.
 */
public final class CollectedJobAccumulator {

    private final int targetLimit;

    private final Map<String, CollectedJobItem> itemsByIdentity = new LinkedHashMap<>();

    /**
     * Creates an accumulator for one collection run.
     *
     * @param targetLimit maximum unique jobs to retain
     */
    public CollectedJobAccumulator(int targetLimit) {
        this.targetLimit = Math.max(targetLimit, 1);
    }

    /**
     * Adds valid jobs in encounter order and ignores identities already seen on earlier pages.
     *
     * @param items candidate jobs
     * @return number of newly retained jobs
     */
    public int addAll(Collection<CollectedJobItem> items) {
        if (items == null || items.isEmpty() || isFull()) {
            return 0;
        }
        int sizeBefore = size();
        for (CollectedJobItem item : items) {
            if (item == null || isFull()) {
                break;
            }
            String identity = identity(item);
            if (StringUtils.hasText(identity)) {
                itemsByIdentity.putIfAbsent(identity, item);
            }
        }
        return size() - sizeBefore;
    }

    /**
     * Returns whether the target unique-job count has been reached.
     *
     * @return true when no more items should be retained
     */
    public boolean isFull() {
        return itemsByIdentity.size() >= targetLimit;
    }

    /**
     * Returns the remaining number of unique jobs that may be retained.
     *
     * @return remaining capacity
     */
    public int remainingCapacity() {
        return Math.max(targetLimit - itemsByIdentity.size(), 0);
    }

    /**
     * Returns the current unique-job count.
     *
     * @return retained item count
     */
    public int size() {
        return itemsByIdentity.size();
    }

    /**
     * Returns an immutable snapshot in first-seen order.
     *
     * @return retained jobs
     */
    public List<CollectedJobItem> items() {
        return List.copyOf(itemsByIdentity.values());
    }

    /**
     * Resolves the strongest stable identity available for one collected job.
     *
     * @param item collected job
     * @return namespaced identity or an empty string when no stable identity exists
     */
    private String identity(CollectedJobItem item) {
        if (StringUtils.hasText(item.getPlatformJobId())) {
            return "id:" + item.getPlatformJobId().trim();
        }
        if (StringUtils.hasText(item.getDetailUrl())) {
            return "url:" + item.getDetailUrl().trim();
        }
        if (StringUtils.hasText(item.getContentHash())) {
            return "hash:" + item.getContentHash().trim();
        }
        return "";
    }
}

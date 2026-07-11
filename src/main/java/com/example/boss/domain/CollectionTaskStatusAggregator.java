package com.example.boss.domain;

import com.example.boss.enums.TaskStatus;
import java.util.List;

/**
 * Aggregates collection task run statuses into the parent collection task status.
 */
public final class CollectionTaskStatusAggregator {

    /**
     * Prevents instantiation.
     */
    private CollectionTaskStatusAggregator() {
    }

    /**
     * Aggregates detail run statuses into one task status.
     *
     * @param statuses detail run statuses
     * @return aggregated task status
     */
    public static TaskStatus aggregate(List<TaskStatus> statuses) {
        if (statuses == null || statuses.isEmpty()) {
            return TaskStatus.FAILED;
        }
        if (statuses.stream().allMatch(status -> status == TaskStatus.CANCELED)) {
            return TaskStatus.CANCELED;
        }
        if (statuses.stream().anyMatch(status -> status == TaskStatus.RUNNING)) {
            return TaskStatus.RUNNING;
        }
        if (statuses.stream().allMatch(status -> status == TaskStatus.SUCCESS)) {
            return TaskStatus.SUCCESS;
        }
        boolean hasSuccess = statuses.stream().anyMatch(status -> status == TaskStatus.SUCCESS);
        boolean hasPartialSuccess = statuses.stream().anyMatch(status -> status == TaskStatus.PARTIAL_SUCCESS);
        boolean hasWaiting = statuses.stream().anyMatch(status -> status == TaskStatus.WAITING_MANUAL);
        if (hasSuccess || hasPartialSuccess) {
            return TaskStatus.PARTIAL_SUCCESS;
        }
        if (hasWaiting) {
            return TaskStatus.WAITING_MANUAL;
        }
        if (statuses.stream().anyMatch(status -> status == TaskStatus.PENDING)) {
            return TaskStatus.PENDING;
        }
        return TaskStatus.FAILED;
    }

    /**
     * Checks whether the task status is terminal for task finish time purposes.
     *
     * @param status task status
     * @return true when no automatic processing remains for the task
     */
    public static boolean isTerminal(TaskStatus status) {
        return status == TaskStatus.SUCCESS
                || status == TaskStatus.FAILED
                || status == TaskStatus.CANCELED
                || status == TaskStatus.PARTIAL_SUCCESS;
    }
}

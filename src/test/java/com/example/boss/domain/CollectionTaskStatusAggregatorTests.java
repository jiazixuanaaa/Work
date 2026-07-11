package com.example.boss.domain;

import com.example.boss.enums.TaskStatus;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for collection task status aggregation rules.
 */
class CollectionTaskStatusAggregatorTests {

    /**
     * Verifies missing run statuses are treated as failed.
     */
    @Test
    void emptyRunsAggregateToFailed() {
        assertThat(CollectionTaskStatusAggregator.aggregate(List.of())).isEqualTo(TaskStatus.FAILED);
    }

    /**
     * Verifies all canceled runs aggregate to canceled.
     */
    @Test
    void allCanceledRunsAggregateToCanceled() {
        assertThat(CollectionTaskStatusAggregator.aggregate(List.of(TaskStatus.CANCELED, TaskStatus.CANCELED)))
                .isEqualTo(TaskStatus.CANCELED);
    }

    /**
     * Verifies running runs take priority over other nonterminal statuses.
     */
    @Test
    void runningRunAggregatesToRunning() {
        assertThat(CollectionTaskStatusAggregator.aggregate(List.of(
                TaskStatus.SUCCESS,
                TaskStatus.RUNNING,
                TaskStatus.WAITING_MANUAL)))
                .isEqualTo(TaskStatus.RUNNING);
    }

    /**
     * Verifies all successful runs aggregate to success.
     */
    @Test
    void allSuccessRunsAggregateToSuccess() {
        assertThat(CollectionTaskStatusAggregator.aggregate(List.of(TaskStatus.SUCCESS, TaskStatus.SUCCESS)))
                .isEqualTo(TaskStatus.SUCCESS);
    }

    /**
     * Verifies mixed success and failed runs aggregate to partial success.
     */
    @Test
    void successAndFailedRunsAggregateToPartialSuccess() {
        assertThat(CollectionTaskStatusAggregator.aggregate(List.of(TaskStatus.SUCCESS, TaskStatus.FAILED)))
                .isEqualTo(TaskStatus.PARTIAL_SUCCESS);
    }

    /**
     * Verifies mixed success and manual waiting runs aggregate to partial success.
     */
    @Test
    void successAndWaitingRunsAggregateToPartialSuccess() {
        assertThat(CollectionTaskStatusAggregator.aggregate(List.of(TaskStatus.SUCCESS, TaskStatus.WAITING_MANUAL)))
                .isEqualTo(TaskStatus.PARTIAL_SUCCESS);
    }

    /**
     * Verifies a run that saved partial data keeps the task in partial-success state.
     */
    @Test
    void partialSuccessRunAggregatesToPartialSuccess() {
        assertThat(CollectionTaskStatusAggregator.aggregate(List.of(TaskStatus.PARTIAL_SUCCESS)))
                .isEqualTo(TaskStatus.PARTIAL_SUCCESS);
    }

    /**
     * Verifies waiting runs without success aggregate to waiting manual.
     */
    @Test
    void waitingRunsWithoutSuccessAggregateToWaitingManual() {
        assertThat(CollectionTaskStatusAggregator.aggregate(List.of(TaskStatus.WAITING_MANUAL, TaskStatus.FAILED)))
                .isEqualTo(TaskStatus.WAITING_MANUAL);
    }

    /**
     * Verifies pending runs without progress aggregate to pending.
     */
    @Test
    void pendingRunsWithoutProgressAggregateToPending() {
        assertThat(CollectionTaskStatusAggregator.aggregate(List.of(TaskStatus.PENDING, TaskStatus.FAILED)))
                .isEqualTo(TaskStatus.PENDING);
    }

    /**
     * Verifies failed-only runs aggregate to failed.
     */
    @Test
    void failedOnlyRunsAggregateToFailed() {
        assertThat(CollectionTaskStatusAggregator.aggregate(List.of(TaskStatus.FAILED, TaskStatus.FAILED)))
                .isEqualTo(TaskStatus.FAILED);
    }

    /**
     * Verifies task statuses that set finish time remain explicit.
     */
    @Test
    void terminalStatusRulesAreExplicit() {
        assertThat(CollectionTaskStatusAggregator.isTerminal(TaskStatus.SUCCESS)).isTrue();
        assertThat(CollectionTaskStatusAggregator.isTerminal(TaskStatus.FAILED)).isTrue();
        assertThat(CollectionTaskStatusAggregator.isTerminal(TaskStatus.CANCELED)).isTrue();
        assertThat(CollectionTaskStatusAggregator.isTerminal(TaskStatus.PARTIAL_SUCCESS)).isTrue();
        assertThat(CollectionTaskStatusAggregator.isTerminal(TaskStatus.PENDING)).isFalse();
        assertThat(CollectionTaskStatusAggregator.isTerminal(TaskStatus.RUNNING)).isFalse();
        assertThat(CollectionTaskStatusAggregator.isTerminal(TaskStatus.WAITING_MANUAL)).isFalse();
    }
}

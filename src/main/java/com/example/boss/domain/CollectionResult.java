package com.example.boss.domain;

import com.example.boss.enums.FailureType;
import com.example.boss.enums.TaskStatus;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Result returned by one platform collector execution.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CollectionResult {

    private TaskStatus status;

    private Integer pageCount;

    private Integer fetchedCount;

    private List<CollectedJobItem> items;

    private FailureType failureType;

    private String failureMessage;

    private String manualActionHint;

    /**
     * Builds a successful collector result.
     *
     * @param pageCount visited page count
     * @param fetchedCount fetched item count
     * @param items collected job items
     * @return successful result
     */
    public static CollectionResult success(Integer pageCount,
                                           Integer fetchedCount,
                                           List<CollectedJobItem> items) {
        return CollectionResult.builder()
                .status(TaskStatus.SUCCESS)
                .pageCount(pageCount)
                .fetchedCount(fetchedCount)
                .items(items == null ? List.of() : items)
                .failureType(null)
                .failureMessage(null)
                .manualActionHint("")
                .build();
    }

    /**
     * Builds a partial-success result that preserves jobs fetched before a recoverable platform block.
     *
     * @param pageCount successfully visited page count
     * @param items collected jobs available for persistence
     * @param failureType reason collection stopped before reaching the target
     * @param failureMessage operator-facing stop reason
     * @param manualActionHint manual recovery instruction
     * @return partial-success result
     */
    public static CollectionResult partialSuccess(Integer pageCount,
                                                  List<CollectedJobItem> items,
                                                  FailureType failureType,
                                                  String failureMessage,
                                                  String manualActionHint) {
        List<CollectedJobItem> safeItems = items == null ? List.of() : items;
        return CollectionResult.builder()
                .status(TaskStatus.PARTIAL_SUCCESS)
                .pageCount(pageCount)
                .fetchedCount(safeItems.size())
                .items(safeItems)
                .failureType(failureType)
                .failureMessage(failureMessage)
                .manualActionHint(manualActionHint == null ? "" : manualActionHint)
                .build();
    }

    /**
     * Builds a waiting-manual result for compliant platform access handling.
     *
     * @param failureType failure type
     * @param failureMessage failure message
     * @param manualActionHint manual action hint
     * @return waiting-manual result
     */
    public static CollectionResult waitingManual(FailureType failureType,
                                                 String failureMessage,
                                                 String manualActionHint) {
        return CollectionResult.builder()
                .status(TaskStatus.WAITING_MANUAL)
                .pageCount(0)
                .fetchedCount(0)
                .items(List.of())
                .failureType(failureType)
                .failureMessage(failureMessage)
                .manualActionHint(manualActionHint)
                .build();
    }

    /**
     * Builds a failed collector result.
     *
     * @param failureType failure type
     * @param failureMessage failure message
     * @return failed result
     */
    public static CollectionResult failed(FailureType failureType, String failureMessage) {
        return CollectionResult.builder()
                .status(TaskStatus.FAILED)
                .pageCount(0)
                .fetchedCount(0)
                .items(List.of())
                .failureType(failureType)
                .failureMessage(failureMessage)
                .manualActionHint("")
                .build();
    }
}

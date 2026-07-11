package com.example.boss.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response item for one job posting snapshot.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class JobSnapshotResponse {

    private Long id;

    private LocalDate snapshotDate;

    private String rawTitle;

    private String rawDescription;

    private LocalDateTime createdAt;
}

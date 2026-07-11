package com.example.boss.dto;

import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response point for one skill trend date.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SkillTrendPointResponse {

    private LocalDate statDate;

    private Integer jobCount;

    private Integer mentionCount;
}

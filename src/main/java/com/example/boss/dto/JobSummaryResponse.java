package com.example.boss.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Summary response for a job posting list row.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class JobSummaryResponse {

    private Long id;

    private String title;

    private String companyName;

    private Long platformId;

    private String platformName;

    private Long directionId;

    private String directionName;

    private String city;

    private String salaryText;

    private BigDecimal salaryMin;

    private BigDecimal salaryMax;

    private String experienceRequirement;

    private String educationRequirement;

    private String detailUrl;

    private LocalDateTime lastSeenAt;
}

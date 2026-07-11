package com.example.boss.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One job item collected from a recruiting platform before database persistence.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CollectedJobItem {

    private String platformJobId;

    private String title;

    private String companyName;

    private String city;

    private String salaryText;

    private BigDecimal salaryMin;

    private BigDecimal salaryMax;

    private String experienceRequirement;

    private String educationRequirement;

    private String detailUrl;

    private LocalDateTime publishTime;

    private String rawDescription;

    private String rawJson;

    private String contentHash;
}

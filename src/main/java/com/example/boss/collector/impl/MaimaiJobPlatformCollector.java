package com.example.boss.collector.impl;

import com.example.boss.config.CollectorProperties;
import com.example.boss.domain.CollectionContext;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Maimai recruiting platform collector.
 */
@Component
public class MaimaiJobPlatformCollector extends AuthorizedBrowserCollectorSupport {

    /**
     * Creates the Maimai collector.
     *
     * @param collectorProperties collector properties
     */
    public MaimaiJobPlatformCollector(CollectorProperties collectorProperties) {
        super("maimai", "脉脉招聘", collectorProperties);
    }

    @Override
    protected String buildSearchUrl(CollectionContext context) {
        return "https://maimai.cn/jobs/search?query=" + encode(context.getKeyword());
    }

    @Override
    protected List<String> cardSelectors() {
        return List.of(".job-card", ".job-item", ".jobs-card", ".search-result-item");
    }

    @Override
    protected List<String> titleSelectors() {
        return List.of(".job-title", ".title", ".position-name", "a");
    }

    @Override
    protected List<String> companySelectors() {
        return List.of(".company-name", ".company", ".org-name");
    }

    @Override
    protected List<String> citySelectors() {
        return List.of(".city", ".workplace", ".job-area");
    }

    @Override
    protected List<String> salarySelectors() {
        return List.of(".salary", ".salary-text", ".job-salary");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected List<String> nextPageSelectors() {
        return List.of("button[aria-label='下一页']", "a[aria-label='下一页']", "a[rel='next']", ".pagination-next");
    }
}

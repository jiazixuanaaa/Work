package com.example.boss.collector.impl;

import com.example.boss.config.CollectorProperties;
import com.example.boss.domain.CollectionContext;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Lagou platform collector.
 */
@Component
public class LagouJobPlatformCollector extends AuthorizedBrowserCollectorSupport {

    /**
     * Creates the Lagou collector.
     *
     * @param collectorProperties collector properties
     */
    public LagouJobPlatformCollector(CollectorProperties collectorProperties) {
        super("lagou", "拉勾", collectorProperties);
    }

    @Override
    protected String buildSearchUrl(CollectionContext context) {
        return "https://www.lagou.com/wn/jobs?kd=" + encode(context.getKeyword());
    }

    @Override
    protected List<String> cardSelectors() {
        return List.of(".item__10RTO", ".job-card", ".position_list_item", ".position-head-wrap");
    }

    @Override
    protected List<String> titleSelectors() {
        return List.of(".position__21iOS", ".position-name", ".job-title", "a");
    }

    @Override
    protected List<String> companySelectors() {
        return List.of(".company-name", ".company__2EsC8", ".company");
    }

    @Override
    protected List<String> citySelectors() {
        return List.of(".city", ".position__21iOS", ".job-area");
    }

    @Override
    protected List<String> salarySelectors() {
        return List.of(".salary", ".money__3Lkgq", ".job-salary");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected List<String> nextPageSelectors() {
        return List.of(".lg-pagination-next", ".pager_next", "a[rel='next']", ".page-next");
    }
}

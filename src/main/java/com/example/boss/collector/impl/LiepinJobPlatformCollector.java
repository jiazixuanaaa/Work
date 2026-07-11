package com.example.boss.collector.impl;

import com.example.boss.config.CollectorProperties;
import com.example.boss.domain.CollectionContext;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Liepin platform collector.
 */
@Component
public class LiepinJobPlatformCollector extends AuthorizedBrowserCollectorSupport {

    /**
     * Creates the Liepin collector.
     *
     * @param collectorProperties collector properties
     */
    public LiepinJobPlatformCollector(CollectorProperties collectorProperties) {
        super("liepin", "猎聘", collectorProperties);
    }

    @Override
    protected String buildSearchUrl(CollectionContext context) {
        return "https://www.liepin.com/zhaopin/?key=" + encode(context.getKeyword());
    }

    @Override
    protected List<String> cardSelectors() {
        return List.of(".job-card-pc-container", ".job-detail-box", ".job-list-box li");
    }

    @Override
    protected List<String> titleSelectors() {
        return List.of(".job-title-box", ".job-title", ".title", "a");
    }

    @Override
    protected List<String> companySelectors() {
        return List.of(".company-name", ".company", ".job-card-company");
    }

    @Override
    protected List<String> citySelectors() {
        return List.of(".job-dq-box", ".city", ".job-area");
    }

    @Override
    protected List<String> salarySelectors() {
        return List.of(".job-salary", ".salary", ".salary-text");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected List<String> nextPageSelectors() {
        return List.of(".ant-pagination-next button", ".ant-pagination-next a", "a[rel='next']", ".page-next");
    }
}

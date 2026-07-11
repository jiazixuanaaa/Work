package com.example.boss.collector.impl;

import com.example.boss.config.CollectorProperties;
import com.example.boss.domain.CollectionContext;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Zhaopin platform collector.
 */
@Component
public class ZhaopinJobPlatformCollector extends AuthorizedBrowserCollectorSupport {

    /**
     * Creates the Zhaopin collector.
     *
     * @param collectorProperties collector properties
     */
    public ZhaopinJobPlatformCollector(CollectorProperties collectorProperties) {
        super("zhaopin", "智联招聘", collectorProperties);
    }

    @Override
    protected String buildSearchUrl(CollectionContext context) {
        return "https://sou.zhaopin.com/?kw=" + encode(context.getKeyword());
    }

    @Override
    protected List<String> cardSelectors() {
        return List.of(".joblist-box__item", ".job-item", ".contentpile__content__wrapper__item");
    }

    @Override
    protected List<String> titleSelectors() {
        return List.of(".jobinfo__name", ".job-title", ".job-name", "a");
    }

    @Override
    protected List<String> companySelectors() {
        return List.of(".companyinfo__name", ".company-name", ".company");
    }

    @Override
    protected List<String> citySelectors() {
        return List.of(".jobinfo__other-info", ".workplace", ".city");
    }

    @Override
    protected List<String> salarySelectors() {
        return List.of(".jobinfo__salary", ".salary", ".job-salary");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected List<String> nextPageSelectors() {
        return List.of("button.soupager__btn--next", ".soupager button:last-child", "a[rel='next']", ".page-next");
    }
}

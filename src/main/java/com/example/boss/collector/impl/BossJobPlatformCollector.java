package com.example.boss.collector.impl;

import com.example.boss.config.CollectorProperties;
import com.example.boss.domain.CollectionContext;
import com.example.boss.domain.CollectionResult;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * BOSS Zhipin platform collector.
 */
@Component
public class BossJobPlatformCollector extends AuthorizedBrowserCollectorSupport {

    private final BossExternalWorkerAdapter externalWorkerAdapter;

    /**
     * Creates the BOSS Zhipin collector.
     *
     * @param collectorProperties collector properties
     * @param externalWorkerAdapter optional BOSS external worker adapter
     */
    public BossJobPlatformCollector(CollectorProperties collectorProperties,
                                    BossExternalWorkerAdapter externalWorkerAdapter) {
        super("boss", "BOSS直聘", collectorProperties);
        this.externalWorkerAdapter = externalWorkerAdapter;
    }

    @Override
    public CollectionResult collect(CollectionContext context) {
        if (externalWorkerAdapter.enabled()) {
            return externalWorkerAdapter.collect(context);
        }
        return super.collect(context);
    }

    @Override
    protected String buildSearchUrl(CollectionContext context) {
        return "https://www.zhipin.com/web/geek/job?query=" + encode(context.getKeyword());
    }

    @Override
    protected List<String> cardSelectors() {
        return List.of(".job-card-wrapper", ".job-primary", ".job-list-box li");
    }

    @Override
    protected List<String> titleSelectors() {
        return List.of(".job-name", ".job-title", ".job-card-left a", "a");
    }

    @Override
    protected List<String> companySelectors() {
        return List.of(".company-name", ".company-text .name", ".company-info");
    }

    @Override
    protected List<String> citySelectors() {
        return List.of(".job-area", ".job-card-left .job-area", ".info-desc");
    }

    @Override
    protected List<String> salarySelectors() {
        return List.of(".salary", ".job-limit .red", ".red");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected List<String> nextPageSelectors() {
        return List.of("a[ka='page-next']", ".options-pages a:last-child", ".ui-icon-arrow-right", "a[rel='next']");
    }
}

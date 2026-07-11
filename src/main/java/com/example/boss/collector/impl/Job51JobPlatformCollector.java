package com.example.boss.collector.impl;

import com.example.boss.config.CollectorProperties;
import com.example.boss.domain.CollectionContext;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * 51job platform collector.
 */
@Component
public class Job51JobPlatformCollector extends AuthorizedBrowserCollectorSupport {

    /**
     * Creates the 51job collector.
     *
     * @param collectorProperties collector properties
     */
    public Job51JobPlatformCollector(CollectorProperties collectorProperties) {
        super("job51", "51job", collectorProperties);
    }

    @Override
    protected String buildSearchUrl(CollectionContext context) {
        return "https://we.51job.com/pc/search?keyword=" + encode(context.getKeyword());
    }

    @Override
    protected List<String> cardSelectors() {
        return List.of(".joblist-item", ".j_joblist .e", ".job_item");
    }

    @Override
    protected List<String> titleSelectors() {
        return List.of(".jname", ".job-title", ".title", "a");
    }

    @Override
    protected List<String> companySelectors() {
        return List.of(".cname", ".company-name", ".company");
    }

    @Override
    protected List<String> citySelectors() {
        return List.of(".area", ".workarea", ".city");
    }

    @Override
    protected List<String> salarySelectors() {
        return List.of(".sal", ".salary", ".job-salary");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected List<String> nextPageSelectors() {
        return List.of("button.btn-next", ".el-pagination .btn-next", "a[rel='next']", ".page-next");
    }
}

package com.example.boss.collector.impl;

import com.example.boss.config.CollectorProperties;
import com.example.boss.domain.CollectedJobItem;
import com.example.boss.domain.CollectionContext;
import com.example.boss.domain.CollectionResult;
import com.example.boss.domain.PlatformAccessBlock;
import com.example.boss.enums.FailureType;
import com.example.boss.enums.TaskStatus;
import com.microsoft.playwright.Page;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * Unit tests for authorized-browser multi-page orchestration without external platform access.
 */
class AuthorizedBrowserCollectorSupportTests {

    /**
     * Verifies pagination continues to the target and removes duplicates returned on adjacent pages.
     */
    @Test
    void collectLoadedPagesDeduplicatesUntilTargetLimit() {
        FakeBrowserCollector collector = new FakeBrowserCollector(List.of(
                List.of(job("a"), job("b")),
                List.of(job("b"), job("c")),
                List.of(job("d"))));

        CollectionResult result = collector.collectLoadedPages(mock(Page.class), "https://example.test", context(3));

        assertThat(result.getStatus()).isEqualTo(TaskStatus.SUCCESS);
        assertThat(result.getPageCount()).isEqualTo(2);
        assertThat(result.getFetchedCount()).isEqualTo(3);
        assertThat(result.getItems())
                .extracting(CollectedJobItem::getPlatformJobId)
                .containsExactly("a", "b", "c");
    }

    /**
     * Verifies jobs fetched before a later captcha are returned as partial success for persistence.
     */
    @Test
    void collectLoadedPagesPreservesItemsWhenLaterPageIsBlocked() {
        FakeBrowserCollector collector = new FakeBrowserCollector(List.of(
                List.of(job("a"), job("b")),
                List.of(job("c"))));
        collector.blockAtPage(1);

        CollectionResult result = collector.collectLoadedPages(mock(Page.class), "https://example.test", context(10));

        assertThat(result.getStatus()).isEqualTo(TaskStatus.PARTIAL_SUCCESS);
        assertThat(result.getPageCount()).isEqualTo(1);
        assertThat(result.getFetchedCount()).isEqualTo(2);
        assertThat(result.getItems()).hasSize(2);
        assertThat(result.getFailureType()).isEqualTo(FailureType.CAPTCHA_REQUIRED);
        assertThat(result.getManualActionHint()).contains("验证码处理后重试");
    }

    /**
     * Verifies a block before any job is read remains a waiting-manual result.
     */
    @Test
    void collectLoadedPagesWaitsForManualActionWhenFirstPageIsBlocked() {
        FakeBrowserCollector collector = new FakeBrowserCollector(List.of(List.of(job("a"))));
        collector.blockAtPage(0);

        CollectionResult result = collector.collectLoadedPages(mock(Page.class), "https://example.test", context(10));

        assertThat(result.getStatus()).isEqualTo(TaskStatus.WAITING_MANUAL);
        assertThat(result.getFetchedCount()).isZero();
        assertThat(result.getItems()).isEmpty();
        assertThat(result.getFailureType()).isEqualTo(FailureType.CAPTCHA_REQUIRED);
    }

    /**
     * Verifies an Edge profile selects Edge first while preserving Chrome and bundled fallbacks.
     */
    @Test
    void browserChannelCandidatesFollowProfileVendor() {
        CollectorProperties edgeProperties = new CollectorProperties();
        edgeProperties.setUserDataDir("C:\\Users\\tester\\AppData\\Local\\Microsoft\\Edge\\User Data");
        FakeBrowserCollector edgeCollector = new FakeBrowserCollector(List.of(), edgeProperties);
        CollectorProperties chromeProperties = new CollectorProperties();
        chromeProperties.setUserDataDir("C:\\Users\\tester\\AppData\\Local\\Google\\Chrome\\User Data");
        FakeBrowserCollector chromeCollector = new FakeBrowserCollector(List.of(), chromeProperties);
        CollectorProperties macEdgeProperties = new CollectorProperties();
        macEdgeProperties.setUserDataDir("/Users/tester/Library/Application Support/Microsoft Edge");
        FakeBrowserCollector macEdgeCollector = new FakeBrowserCollector(List.of(), macEdgeProperties);
        CollectorProperties chromiumProperties = new CollectorProperties();
        chromiumProperties.setUserDataDir("/home/tester/.config/chromium");
        FakeBrowserCollector chromiumCollector = new FakeBrowserCollector(List.of(), chromiumProperties);

        assertThat(edgeCollector.browserChannelCandidates()).containsExactly("msedge", "chrome", "");
        assertThat(chromeCollector.browserChannelCandidates()).containsExactly("chrome", "msedge", "");
        assertThat(macEdgeCollector.browserChannelCandidates()).containsExactly("msedge", "chrome", "");
        assertThat(chromiumCollector.browserChannelCandidates()).containsExactly("", "chrome", "msedge");
    }

    private CollectionContext context(int targetLimit) {
        return CollectionContext.builder()
                .keyword("Java")
                .targetLimit(targetLimit)
                .build();
    }

    private CollectedJobItem job(String platformJobId) {
        return CollectedJobItem.builder()
                .platformJobId(platformJobId)
                .title("Job " + platformJobId)
                .build();
    }

    /**
     * Deterministic collector test double for page orchestration.
     */
    private static final class FakeBrowserCollector extends AuthorizedBrowserCollectorSupport {

        private final List<List<CollectedJobItem>> pages;

        private int pageIndex;

        private int blockedPageIndex = -1;

        /**
         * Creates a deterministic collector over fixed pages.
         *
         * @param pages fixed page results
         */
        private FakeBrowserCollector(List<List<CollectedJobItem>> pages) {
            this(pages, new CollectorProperties());
        }

        /**
         * Creates a deterministic collector with explicit runtime properties.
         *
         * @param pages fixed page results
         * @param collectorProperties collector properties
         */
        private FakeBrowserCollector(List<List<CollectedJobItem>> pages, CollectorProperties collectorProperties) {
            super("test", "测试平台", collectorProperties);
            this.pages = pages;
        }

        /**
         * Marks one page as requiring a captcha.
         *
         * @param pageIndex zero-based page index
         */
        private void blockAtPage(int pageIndex) {
            this.blockedPageIndex = pageIndex;
        }

        @Override
        protected String buildSearchUrl(CollectionContext context) {
            return "https://example.test";
        }

        @Override
        protected List<String> cardSelectors() {
            return List.of(".job");
        }

        @Override
        protected List<CollectedJobItem> parseItems(Page page,
                                                    String searchUrl,
                                                    CollectionContext context,
                                                    int itemLimit) {
            return pages.get(pageIndex).stream().limit(itemLimit).toList();
        }

        @Override
        protected PlatformAccessBlock detectAccessBlock(Page page) {
            if (pageIndex == blockedPageIndex) {
                return PlatformAccessBlock.blocked(FailureType.CAPTCHA_REQUIRED, "需要人工完成验证码或安全验证");
            }
            return PlatformAccessBlock.allowed();
        }

        @Override
        protected boolean advancePage(Page page) {
            if (pageIndex + 1 >= pages.size()) {
                return false;
            }
            pageIndex++;
            return true;
        }
    }
}

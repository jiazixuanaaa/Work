package com.example.boss.collector.impl;

import com.example.boss.collector.SalaryParser;
import com.example.boss.config.CollectorProperties;
import com.example.boss.domain.CollectedJobAccumulator;
import com.example.boss.domain.CollectedJobItem;
import com.example.boss.domain.CollectionContext;
import com.example.boss.domain.CollectionResult;
import com.example.boss.domain.PlatformAccessBlock;
import com.example.boss.domain.PlatformAccessBlockDetector;
import com.example.boss.enums.FailureType;
import com.example.boss.enums.TaskStatus;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.WaitUntilState;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import org.springframework.util.StringUtils;

/**
 * Base collector that uses an authorized local browser profile and stops at login, captcha, or access limits.
 */
public abstract class AuthorizedBrowserCollectorSupport extends ManualLoginRequiredCollectorSupport {

    private static final int MAX_PAGE_ITERATIONS = 100;

    private static final int MAX_STAGNANT_PAGE_ITERATIONS = 2;

    private static final double PAGE_ADVANCE_WAIT_MS = 800D;

    private final CollectorProperties collectorProperties;

    /**
     * Creates the authorized browser collector support.
     *
     * @param platformCode platform code
     * @param platformName platform display name
     * @param collectorProperties collector properties
     */
    protected AuthorizedBrowserCollectorSupport(String platformCode,
                                                String platformName,
                                                CollectorProperties collectorProperties) {
        super(platformCode, platformName);
        this.collectorProperties = collectorProperties;
    }

    @Override
    public CollectionResult collect(CollectionContext context) {
        if (!Boolean.TRUE.equals(collectorProperties.getRealEnabled())) {
            return waitingManual(context, FailureType.LOGIN_REQUIRED, platformName() + " 真实页面采集未启用，需要先配置授权浏览器会话");
        }
        if (!StringUtils.hasText(collectorProperties.getUserDataDir())) {
            return waitingManual(context, FailureType.LOGIN_REQUIRED, platformName() + " 缺少授权浏览器会话目录");
        }

        String searchUrl = buildSearchUrl(context);
        try (Playwright playwright = Playwright.create();
             BrowserContext browserContext = launchContext(playwright)) {
            Page page = browserContext.pages().isEmpty() ? browserContext.newPage() : browserContext.pages().get(0);
            page.navigate(searchUrl, new Page.NavigateOptions()
                    .setWaitUntil(WaitUntilState.DOMCONTENTLOADED)
                    .setTimeout(pageTimeoutMs()));
            page.waitForTimeout(PAGE_ADVANCE_WAIT_MS);
            return collectLoadedPages(page, searchUrl, context);
        } catch (RuntimeException exception) {
            return CollectionResult.builder()
                    .status(TaskStatus.FAILED)
                    .pageCount(0)
                    .fetchedCount(0)
                    .items(List.of())
                    .failureType(FailureType.NETWORK_ERROR)
                    .failureMessage(platformName() + " 页面采集失败: " + exception.getMessage())
                    .manualActionHint("")
                    .build();
        }
    }

    /**
     * Builds a platform-specific search URL.
     *
     * @param context collection context
     * @return search URL
     */
    protected abstract String buildSearchUrl(CollectionContext context);

    /**
     * Returns platform-specific job card selectors.
     *
     * @return card selectors
     */
    protected abstract List<String> cardSelectors();

    /**
     * Returns title selectors relative to a card.
     *
     * @return title selectors
     */
    protected List<String> titleSelectors() {
        return List.of(".job-title", ".job-name", ".position-name", "a");
    }

    /**
     * Returns company selectors relative to a card.
     *
     * @return company selectors
     */
    protected List<String> companySelectors() {
        return List.of(".company-name", ".company", ".company-info");
    }

    /**
     * Returns city selectors relative to a card.
     *
     * @return city selectors
     */
    protected List<String> citySelectors() {
        return List.of(".job-area", ".city", ".workplace", ".area");
    }

    /**
     * Returns salary selectors relative to a card.
     *
     * @return salary selectors
     */
    protected List<String> salarySelectors() {
        return List.of(".salary", ".job-salary", ".salary-text");
    }

    /**
     * Returns experience selectors relative to a card.
     *
     * @return experience selectors
     */
    protected List<String> experienceSelectors() {
        return List.of(".experience", ".job-experience", ".tag-list");
    }

    /**
     * Returns education selectors relative to a card.
     *
     * @return education selectors
     */
    protected List<String> educationSelectors() {
        return List.of(".education", ".job-education", ".tag-list");
    }

    /**
     * Returns selectors for a next-page control, ordered from specific semantics to generic fallbacks.
     *
     * @return next-page selectors
     */
    protected List<String> nextPageSelectors() {
        return List.of(
                "a[rel='next']",
                "button[aria-label='下一页']",
                "a[aria-label='下一页']",
                ".el-pagination .btn-next",
                ".ant-pagination-next button",
                ".pagination-next",
                ".page-next");
    }

    /**
     * Encodes one query parameter value.
     *
     * @param value raw value
     * @return encoded value
     */
    protected String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    /**
     * Launches a persistent authorized browser context through the configured vendor and fallback channels.
     *
     * @param playwright active Playwright runtime
     * @return launched persistent browser context
     * @throws IllegalStateException when every available browser channel fails to launch
     */
    private BrowserContext launchContext(Playwright playwright) {
        List<String> failures = new ArrayList<>();
        RuntimeException lastException = null;
        for (String channel : browserChannelCandidates()) {
            BrowserType.LaunchPersistentContextOptions options = new BrowserType.LaunchPersistentContextOptions()
                    .setHeadless(Boolean.TRUE.equals(collectorProperties.getHeadless()))
                    .setTimeout(pageTimeoutMs());
            if (StringUtils.hasText(channel)) {
                options.setChannel(channel);
            }
            try {
                return playwright.chromium().launchPersistentContext(
                        Path.of(collectorProperties.getUserDataDir()),
                        options);
            } catch (RuntimeException exception) {
                lastException = exception;
                failures.add(browserChannelName(channel) + ": " + conciseMessage(exception));
            }
        }
        throw new IllegalStateException(
                "无法启动授权浏览器，已尝试 " + String.join("；", failures),
                lastException);
    }

    /**
     * Resolves browser channels from the configured profile path before falling back to Playwright Chromium.
     *
     * @return ordered channel candidates; an empty value represents bundled Chromium
     */
    List<String> browserChannelCandidates() {
        String profilePath = nullToEmpty(collectorProperties.getUserDataDir()).toLowerCase(Locale.ROOT);
        if (profilePath.contains("microsoft\\edge")
                || profilePath.contains("microsoft/edge")
                || profilePath.contains("microsoft edge")
                || profilePath.contains("msedge")) {
            return List.of("msedge", "chrome", "");
        }
        if (profilePath.contains("chromium")) {
            return List.of("", "chrome", "msedge");
        }
        return List.of("chrome", "msedge", "");
    }

    /**
     * Resolves an operator-facing name for one Playwright browser channel.
     *
     * @param channel Playwright channel value; an empty value represents bundled Chromium
     * @return display name used in launch diagnostics
     */
    private String browserChannelName(String channel) {
        return StringUtils.hasText(channel) ? channel : "Playwright Chromium";
    }

    /**
     * Normalizes and bounds one browser launch exception message for task diagnostics.
     *
     * @param exception browser launch failure
     * @return single-line diagnostic no longer than 300 characters
     */
    private String conciseMessage(RuntimeException exception) {
        String message = exception.getMessage();
        if (!StringUtils.hasText(message)) {
            return exception.getClass().getSimpleName();
        }
        String normalized = message.trim().replaceAll("\\s+", " ");
        return normalized.length() <= 300 ? normalized : normalized.substring(0, 300);
    }

    /**
     * Resolves the configured page timeout with a defensive default for invalid runtime values.
     *
     * @return timeout in milliseconds
     */
    private double pageTimeoutMs() {
        Integer timeoutMs = collectorProperties.getPageTimeoutMs();
        return timeoutMs == null || timeoutMs < 1000 ? 30000D : timeoutMs.doubleValue();
    }

    /**
     * Collects loaded pages until the target is reached, the platform has no next page, or progress stops.
     *
     * @param page loaded search page
     * @param searchUrl original search URL
     * @param context collection context
     * @return standard collection result
     */
    CollectionResult collectLoadedPages(Page page, String searchUrl, CollectionContext context) {
        int targetLimit = context.getTargetLimit() == null ? 300 : Math.max(context.getTargetLimit(), 1);
        CollectedJobAccumulator accumulator = new CollectedJobAccumulator(targetLimit);
        int pageCount = 0;
        int stagnantPageIterations = 0;
        while (!accumulator.isFull() && pageCount < MAX_PAGE_ITERATIONS) {
            PlatformAccessBlock accessBlock = detectAccessBlock(page);
            if (accessBlock.blocked()) {
                String message = platformName() + " " + accessBlock.message();
                if (accumulator.size() == 0) {
                    return waitingManual(context, accessBlock.failureType(), message);
                }
                return CollectionResult.partialSuccess(
                        pageCount,
                        accumulator.items(),
                        accessBlock.failureType(),
                        message,
                        manualActionHint(context));
            }

            pageCount++;
            int addedCount = accumulator.addAll(parseItems(
                    page,
                    searchUrl,
                    context,
                    targetLimit));
            stagnantPageIterations = addedCount == 0 ? stagnantPageIterations + 1 : 0;
            if (accumulator.isFull() || stagnantPageIterations >= MAX_STAGNANT_PAGE_ITERATIONS) {
                break;
            }
            if (!advancePage(page)) {
                break;
            }
        }

        if (accumulator.size() == 0) {
            return CollectionResult.builder()
                    .status(TaskStatus.FAILED)
                    .pageCount(pageCount)
                    .fetchedCount(0)
                    .items(List.of())
                    .failureType(FailureType.PAGE_STRUCTURE_CHANGED)
                    .failureMessage(platformName() + " 页面结构未匹配到岗位卡片")
                    .manualActionHint("")
                    .build();
        }
        return CollectionResult.success(pageCount, accumulator.size(), accumulator.items());
    }

    /**
     * Detects whether the currently loaded page requires compliant manual intervention.
     *
     * @param page current page
     * @return access block result
     */
    protected PlatformAccessBlock detectAccessBlock(Page page) {
        return PlatformAccessBlockDetector.detect(page.content());
    }

    /**
     * Parses one currently loaded search result page.
     *
     * @param page current page
     * @param searchUrl original search URL
     * @param context collection context
     * @param itemLimit maximum items to return from this page
     * @return parsed jobs
     */
    protected List<CollectedJobItem> parseItems(Page page,
                                                String searchUrl,
                                                CollectionContext context,
                                                int itemLimit) {
        List<CollectedJobItem> items = new ArrayList<>();
        if (itemLimit <= 0) {
            return items;
        }
        for (String selector : cardSelectors()) {
            Locator cards = page.locator(selector);
            int count = Math.min(cards.count(), itemLimit);
            for (int index = 0; index < count; index++) {
                CollectedJobItem item = parseOneCard(cards.nth(index), searchUrl, context);
                if (item != null) {
                    items.add(item);
                }
            }
            if (!items.isEmpty()) {
                break;
            }
        }
        return items;
    }

    /**
     * Advances through a semantic next-page control or an infinite-scroll result list.
     *
     * @param page current search page
     * @return true when page content changed enough to attempt another parse
     */
    protected boolean advancePage(Page page) {
        String beforeFingerprint = pageFingerprint(page);
        for (String selector : nextPageSelectors()) {
            try {
                Locator candidates = page.locator(selector);
                if (candidates.count() == 0) {
                    continue;
                }
                Locator nextPage = candidates.first();
                if (!nextPage.isVisible() || !nextPage.isEnabled() || isDisabled(nextPage)) {
                    continue;
                }
                nextPage.click(new Locator.ClickOptions().setTimeout(Math.min(pageTimeoutMs(), 5000D)));
                page.waitForTimeout(PAGE_ADVANCE_WAIT_MS);
                if (!beforeFingerprint.equals(pageFingerprint(page))) {
                    return true;
                }
            } catch (RuntimeException ignored) {
                // Continue with another semantic selector or the bounded scroll fallback.
            }
        }
        return advanceInfiniteScroll(page, beforeFingerprint);
    }

    /**
     * Performs one bounded infinite-scroll attempt when no semantic next-page control advances results.
     *
     * @param page current page
     * @param beforeFingerprint page fingerprint before scrolling
     * @return true when visible result content changed
     */
    private boolean advanceInfiniteScroll(Page page, String beforeFingerprint) {
        try {
            page.evaluate("window.scrollTo(0, document.body.scrollHeight)");
            page.waitForTimeout(PAGE_ADVANCE_WAIT_MS);
            return !beforeFingerprint.equals(pageFingerprint(page));
        } catch (RuntimeException exception) {
            return false;
        }
    }

    /**
     * Detects common disabled states not consistently represented by the DOM enabled property.
     *
     * @param locator pagination control
     * @return true when the control is marked disabled
     */
    private boolean isDisabled(Locator locator) {
        String ariaDisabled = locator.getAttribute("aria-disabled");
        String className = locator.getAttribute("class");
        return "true".equalsIgnoreCase(ariaDisabled)
                || (StringUtils.hasText(className) && className.toLowerCase(Locale.ROOT).contains("disabled"));
    }

    /**
     * Builds a lightweight fingerprint from URL, matched card count, and boundary card text.
     *
     * @param page current page
     * @return page fingerprint
     */
    private String pageFingerprint(Page page) {
        StringBuilder fingerprint = new StringBuilder(nullToEmpty(page.url()));
        for (String selector : cardSelectors()) {
            try {
                Locator cards = page.locator(selector);
                int count = cards.count();
                if (count > 0) {
                    fingerprint.append('|').append(selector).append('|').append(count)
                            .append('|').append(safeText(cards.first()))
                            .append('|').append(safeText(cards.nth(count - 1)));
                    break;
                }
            } catch (RuntimeException ignored) {
                // Continue because a stale selector must not terminate pagination detection.
            }
        }
        return fingerprint.toString();
    }

    /**
     * Converts one platform result card into the normalized collection model.
     *
     * @param card result card locator
     * @param searchUrl source search URL
     * @param context collection context
     * @return normalized item, or null when the card has no usable title
     */
    private CollectedJobItem parseOneCard(Locator card, String searchUrl, CollectionContext context) {
        String title = firstText(card, titleSelectors());
        if (!StringUtils.hasText(title)) {
            return null;
        }
        String companyName = firstText(card, companySelectors());
        String salaryText = firstText(card, salarySelectors());
        String city = firstText(card, citySelectors());
        String experience = firstText(card, experienceSelectors());
        String education = firstText(card, educationSelectors());
        String detailUrl = absoluteUrl(searchUrl, firstAttribute(card, List.of("a"), "href"));
        String rawText = safeText(card);
        String platformJobId = platformJobId(detailUrl, title, companyName, rawText);
        String rawJson = "{\"platform\":\"" + platformCode() + "\",\"searchKeyword\":\""
                + escapeJson(context.getKeyword()) + "\",\"sourceUrl\":\"" + escapeJson(searchUrl) + "\"}";
        return CollectedJobItem.builder()
                .platformJobId(platformJobId)
                .title(title)
                .companyName(StringUtils.hasText(companyName) ? companyName : "")
                .city(StringUtils.hasText(city) ? city : "")
                .salaryText(StringUtils.hasText(salaryText) ? salaryText : "")
                .salaryMin(SalaryParser.parseMonthlyMin(salaryText))
                .salaryMax(SalaryParser.parseMonthlyMax(salaryText))
                .experienceRequirement(StringUtils.hasText(experience) ? experience : "")
                .educationRequirement(StringUtils.hasText(education) ? education : "")
                .detailUrl(StringUtils.hasText(detailUrl) ? detailUrl : searchUrl)
                .publishTime(LocalDateTime.now())
                .rawDescription(rawText)
                .rawJson(rawJson)
                .contentHash(hash(String.join("\n", title, companyName, salaryText, city, rawText)))
                .build();
    }

    /**
     * Reads the first nonblank text matched by an ordered selector list.
     *
     * @param root card root locator
     * @param selectors selectors ordered by preference
     * @return trimmed text or an empty string
     */
    private String firstText(Locator root, List<String> selectors) {
        for (String selector : selectors) {
            try {
                Locator locator = root.locator(selector);
                if (locator.count() > 0) {
                    String value = locator.first().textContent();
                    if (StringUtils.hasText(value)) {
                        return value.trim();
                    }
                }
            } catch (RuntimeException ignored) {
                // Continue with the next selector because platform pages change frequently.
            }
        }
        return "";
    }

    /**
     * Reads the first nonblank attribute matched by an ordered selector list.
     *
     * @param root card root locator
     * @param selectors selectors ordered by preference
     * @param attributeName attribute to read
     * @return trimmed attribute value or an empty string
     */
    private String firstAttribute(Locator root, List<String> selectors, String attributeName) {
        for (String selector : selectors) {
            try {
                Locator locator = root.locator(selector);
                if (locator.count() > 0) {
                    String value = locator.first().getAttribute(attributeName);
                    if (StringUtils.hasText(value)) {
                        return value.trim();
                    }
                }
            } catch (RuntimeException ignored) {
                // Continue with the next selector because platform pages change frequently.
            }
        }
        return "";
    }

    /**
     * Reads locator text without allowing transient DOM errors to abort collection.
     *
     * @param locator source locator
     * @return trimmed text or an empty string
     */
    private String safeText(Locator locator) {
        try {
            String value = locator.textContent();
            return StringUtils.hasText(value) ? value.trim() : "";
        } catch (RuntimeException exception) {
            return "";
        }
    }

    /**
     * Resolves a platform card link against the current search URL.
     *
     * @param baseUrl current search URL
     * @param candidate card link value
     * @return resolved URL, original candidate when resolution fails, or an empty string
     */
    private String absoluteUrl(String baseUrl, String candidate) {
        if (!StringUtils.hasText(candidate)) {
            return "";
        }
        try {
            return URI.create(baseUrl).resolve(candidate.trim()).toString();
        } catch (RuntimeException exception) {
            return candidate.trim();
        }
    }

    /**
     * Builds a stable platform-local job identity from the strongest available card data.
     *
     * @param detailUrl normalized detail URL
     * @param title job title
     * @param companyName company name
     * @param rawText raw card text
     * @return platform job identity bounded for persistence
     */
    private String platformJobId(String detailUrl, String title, String companyName, String rawText) {
        if (StringUtils.hasText(detailUrl)) {
            return detailUrl.length() <= 128 ? detailUrl : hash(detailUrl).substring(0, 32);
        }
        return hash(String.join("\n", nullToEmpty(title), nullToEmpty(companyName), nullToEmpty(rawText))).substring(0, 32);
    }

    /**
     * Produces a deterministic SHA-256 hash for deduplication and content tracking.
     *
     * @param raw source content
     * @return lowercase hexadecimal hash
     */
    private String hash(String raw) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(messageDigest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to hash collected job content", exception);
        }
    }

    /**
     * Escapes a nullable string for the small raw metadata JSON payload.
     *
     * @param value raw value
     * @return JSON-safe value without surrounding quotes
     */
    private String escapeJson(String value) {
        return nullToEmpty(value).replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /**
     * Normalizes nullable text for hashing and diagnostics.
     *
     * @param value nullable value
     * @return original value or an empty string
     */
    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

}

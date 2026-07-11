package com.example.boss.service.impl;

import com.example.boss.dto.BrowserProfileOptionResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for operating-system-specific browser profile discovery.
 */
class BrowserProfileDiscoveryServiceImplTests {

    @TempDir
    private Path tempDir;

    /**
     * Verifies Windows discovery returns readable Chrome and Edge roots in recommendation order.
     *
     * @throws IOException when the test profile directories cannot be created
     */
    @Test
    void discoverFindsWindowsChromeAndEdgeProfiles() throws IOException {
        Path localAppData = tempDir.resolve("LocalAppData");
        Path chrome = Files.createDirectories(localAppData.resolve("Google/Chrome/User Data"));
        Path edge = Files.createDirectories(localAppData.resolve("Microsoft/Edge/User Data"));
        BrowserProfileDiscoveryServiceImpl service = new BrowserProfileDiscoveryServiceImpl(
                "Windows 11",
                tempDir,
                Map.of("LOCALAPPDATA", localAppData.toString()));

        List<BrowserProfileOptionResponse> profiles = service.discover();

        assertThat(profiles).extracting(BrowserProfileOptionResponse::getBrowserCode)
                .containsExactly("chrome", "edge");
        assertThat(profiles).extracting(BrowserProfileOptionResponse::getUserDataDir)
                .containsExactly(chrome.toString(), edge.toString());
        assertThat(profiles.get(0).getRecommended()).isTrue();
        assertThat(profiles.get(1).getRecommended()).isFalse();
    }

    /**
     * Verifies Linux discovery ignores missing candidates and returns an existing Chromium root.
     *
     * @throws IOException when the test profile directory cannot be created
     */
    @Test
    void discoverFindsExistingLinuxChromiumProfile() throws IOException {
        Path chromium = Files.createDirectories(tempDir.resolve(".config/chromium"));
        BrowserProfileDiscoveryServiceImpl service = new BrowserProfileDiscoveryServiceImpl(
                "Linux",
                tempDir,
                Map.of());

        List<BrowserProfileOptionResponse> profiles = service.discover();

        assertThat(profiles).singleElement().satisfies(profile -> {
            assertThat(profile.getBrowserCode()).isEqualTo("chromium");
            assertThat(profile.getUserDataDir()).isEqualTo(chromium.toString());
            assertThat(profile.getRecommended()).isTrue();
        });
    }

    /**
     * Verifies discovery returns a stable empty list when no supported browser profile exists.
     */
    @Test
    void discoverReturnsEmptyListWhenNoProfileExists() {
        BrowserProfileDiscoveryServiceImpl service = new BrowserProfileDiscoveryServiceImpl(
                "Windows 11",
                tempDir,
                Map.of("LOCALAPPDATA", tempDir.resolve("missing").toString()));

        assertThat(service.discover()).isEmpty();
    }
}

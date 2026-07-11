package com.example.boss.service.impl;

import com.example.boss.dto.BrowserProfileOptionResponse;
import com.example.boss.service.BrowserProfileDiscoveryService;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Filesystem-based browser profile discovery for Windows, macOS, and Linux desktop environments.
 */
@Service
public class BrowserProfileDiscoveryServiceImpl implements BrowserProfileDiscoveryService {

    private final String operatingSystemName;

    private final Path userHome;

    private final Map<String, String> environment;

    /**
     * Creates discovery using the current process operating system and environment.
     */
    public BrowserProfileDiscoveryServiceImpl() {
        this(
                System.getProperty("os.name", ""),
                resolveUserHome(System.getProperty("user.home", ".")),
                System.getenv());
    }

    /**
     * Creates deterministic discovery inputs for local tests.
     *
     * @param operatingSystemName operating system name
     * @param userHome current user home directory
     * @param environment environment variables
     */
    BrowserProfileDiscoveryServiceImpl(String operatingSystemName,
                                       Path userHome,
                                       Map<String, String> environment) {
        this.operatingSystemName = operatingSystemName == null ? "" : operatingSystemName;
        this.userHome = userHome == null ? Path.of(".").toAbsolutePath().normalize() : userHome;
        this.environment = environment == null ? Map.of() : Map.copyOf(environment);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<BrowserProfileOptionResponse> discover() {
        Map<String, BrowserProfileOptionResponse> optionsByPath = new LinkedHashMap<>();
        String normalizedOperatingSystem = operatingSystemName.toLowerCase(Locale.ROOT);
        if (normalizedOperatingSystem.contains("win")) {
            discoverWindows(optionsByPath);
        } else if (normalizedOperatingSystem.contains("mac")) {
            discoverMac(optionsByPath);
        } else {
            discoverLinux(optionsByPath);
        }
        List<BrowserProfileOptionResponse> options = new ArrayList<>(optionsByPath.values());
        for (int index = 0; index < options.size(); index++) {
            options.get(index).setRecommended(index == 0);
        }
        return List.copyOf(options);
    }

    /**
     * Adds standard Windows browser profile roots.
     *
     * @param optionsByPath detected options keyed by normalized path
     */
    private void discoverWindows(Map<String, BrowserProfileOptionResponse> optionsByPath) {
        Path localAppData = environmentPath("LOCALAPPDATA");
        if (localAppData == null) {
            localAppData = userHome.resolve("AppData").resolve("Local");
        }
        addIfAvailable(optionsByPath, "chrome", "Google Chrome",
                localAppData.resolve("Google").resolve("Chrome").resolve("User Data"));
        addIfAvailable(optionsByPath, "edge", "Microsoft Edge",
                localAppData.resolve("Microsoft").resolve("Edge").resolve("User Data"));
        addIfAvailable(optionsByPath, "chromium", "Chromium",
                localAppData.resolve("Chromium").resolve("User Data"));
    }

    /**
     * Adds standard macOS browser profile roots.
     *
     * @param optionsByPath detected options keyed by normalized path
     */
    private void discoverMac(Map<String, BrowserProfileOptionResponse> optionsByPath) {
        Path applicationSupport = userHome.resolve("Library").resolve("Application Support");
        addIfAvailable(optionsByPath, "chrome", "Google Chrome",
                applicationSupport.resolve("Google").resolve("Chrome"));
        addIfAvailable(optionsByPath, "edge", "Microsoft Edge",
                applicationSupport.resolve("Microsoft Edge"));
        addIfAvailable(optionsByPath, "chromium", "Chromium",
                applicationSupport.resolve("Chromium"));
    }

    /**
     * Adds standard Linux browser profile roots.
     *
     * @param optionsByPath detected options keyed by normalized path
     */
    private void discoverLinux(Map<String, BrowserProfileOptionResponse> optionsByPath) {
        Path configRoot = userHome.resolve(".config");
        addIfAvailable(optionsByPath, "chrome", "Google Chrome", configRoot.resolve("google-chrome"));
        addIfAvailable(optionsByPath, "edge", "Microsoft Edge", configRoot.resolve("microsoft-edge"));
        addIfAvailable(optionsByPath, "chromium", "Chromium", configRoot.resolve("chromium"));
    }

    /**
     * Adds one browser option when its user-data directory is an existing readable directory.
     *
     * @param optionsByPath detected options keyed by normalized path
     * @param browserCode stable browser code
     * @param browserName user-facing browser name
     * @param path candidate user-data directory
     */
    private void addIfAvailable(Map<String, BrowserProfileOptionResponse> optionsByPath,
                                String browserCode,
                                String browserName,
                                Path path) {
        try {
            Path normalizedPath = path.toAbsolutePath().normalize();
            if (!Files.isDirectory(normalizedPath) || !Files.isReadable(normalizedPath)) {
                return;
            }
            String pathText = normalizedPath.toString();
            optionsByPath.putIfAbsent(pathText.toLowerCase(Locale.ROOT), BrowserProfileOptionResponse.builder()
                    .browserCode(browserCode)
                    .browserName(browserName)
                    .userDataDir(pathText)
                    .recommended(false)
                    .setupHint("先用该浏览器登录招聘平台，采集前完全退出浏览器以释放用户目录")
                    .build());
        } catch (InvalidPathException | SecurityException ignored) {
            // An inaccessible local path is omitted because the frontend cannot use it.
        }
    }

    /**
     * Resolves one environment path without throwing on malformed external input.
     *
     * @param variableName environment variable name
     * @return normalized path or null when unavailable
     */
    private Path environmentPath(String variableName) {
        String value = environment.get(variableName);
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Path.of(value.trim());
        } catch (InvalidPathException exception) {
            return null;
        }
    }

    /**
     * Resolves the process user-home property with a defensive fallback.
     *
     * @param value user-home property value
     * @return usable path
     */
    private static Path resolveUserHome(String value) {
        try {
            return Path.of(StringUtils.hasText(value) ? value : ".").toAbsolutePath().normalize();
        } catch (InvalidPathException exception) {
            return Path.of(".").toAbsolutePath().normalize();
        }
    }
}

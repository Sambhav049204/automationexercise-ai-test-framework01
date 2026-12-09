package com.automationexercise.framework.driver;

import com.automationexercise.framework.config.ConfigReader;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.chromium.ChromiumDriver;
import org.openqa.selenium.chromium.ChromiumOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;

/** Creates configured WebDriver instances. Stateless: it never stores a driver. */
public final class DriverFactory {

    private static final Logger LOG = LogManager.getLogger(DriverFactory.class);

    /**
     * Ad and tracking hosts. The site serves Google ads, including full-screen "vignette" ads that cover
     * the page and intercept clicks (the URL then ends in #google_vignette). Blocking them keeps tests stable.
     */
    private static final List<String> BLOCKED_URL_PATTERNS = List.of(
            "*googlesyndication.com*",
            "*doubleclick.net*",
            "*googleadservices.com*",
            "*adservice.google.*",
            "*adtrafficquality.google*",
            "*fundingchoicesmessages.google.com*",
            "*google-analytics.com*",
            "*googletagmanager.com*");

    private DriverFactory() {
        // utility class
    }

    public static WebDriver createDriver(BrowserType browser, boolean headless) {
        LOG.info("Creating {} driver (headless={})", browser, headless);

        WebDriver driver = switch (browser) {
            case CHROME -> new ChromeDriver(configure(new ChromeOptions(), headless, "--incognito"));
            case EDGE -> new EdgeDriver(configure(new EdgeOptions(), headless, "--inprivate"));
        };

        try {
            // No implicit wait on purpose: all waiting is explicit (WaitUtils).
            driver.manage().timeouts()
                    .pageLoadTimeout(Duration.ofSeconds(ConfigReader.getInt("page.load.timeout.seconds")));
            if (!headless) {
                driver.manage().window().maximize();
            }
            if (ConfigReader.getBoolean("block.ads")) {
                blockAds(driver);
            }
        } catch (RuntimeException e) {
            driver.quit(); // do not leak a browser if configuration fails
            throw e;
        }
        return driver;
    }

    /**
     * True when browsers open in incognito / InPrivate mode. In that mode Chrome does not reliably finish
     * automated downloads (the file stays as .tmp), so tests must not rely on downloaded files.
     */
    public static boolean isIncognito() {
        return Boolean.parseBoolean(ConfigReader.get("incognito", "false"));
    }

    /** Folder the browser saves downloads to (absolute, so the browser and the tests agree on it). */
    public static Path downloadDirectory() {
        return Path.of(ConfigReader.get("download.dir", "downloads")).toAbsolutePath();
    }

    private static <T extends ChromiumOptions<T>> T configure(T options, boolean headless, String privateModeFlag) {
        options.addArguments("--disable-notifications", "--disable-search-engine-choice-screen");
        if (headless) {
            options.addArguments("--headless=new", "--window-size=1920,1080");
        }
        // Chrome incognito / Edge InPrivate. Each test already gets a fresh profile; this makes it visible too.
        if (isIncognito()) {
            options.addArguments(privateModeFlag);
        }
        options.setExperimentalOption("prefs", Map.of(
                "download.default_directory", downloadDirectory().toString(),
                "download.prompt_for_download", false,
                "safebrowsing.enabled", true));
        return options;
    }

    /** Uses the DevTools protocol, which works the same in Chrome and Edge. */
    private static void blockAds(WebDriver driver) {
        if (driver instanceof ChromiumDriver chromium) {
            chromium.executeCdpCommand("Network.enable", Map.of());
            chromium.executeCdpCommand("Network.setBlockedURLs", Map.of("urls", BLOCKED_URL_PATTERNS));
            LOG.debug("Blocking {} ad and tracking URL patterns", BLOCKED_URL_PATTERNS.size());
        }
    }
}

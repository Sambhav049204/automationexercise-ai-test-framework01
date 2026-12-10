package com.automationexercise.framework.base;

import com.automationexercise.framework.config.ConfigReader;
import com.automationexercise.framework.utils.SiteHealth;
import com.automationexercise.framework.utils.WaitUtils;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.Alert;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.TimeoutException;

/**
 * Parent of all page objects. Provides waiting, logging and safe element actions.
 * Actions are protected on purpose: tests talk to page methods (business actions),
 * never to raw locators. Pages contain no assertions.
 */
public abstract class BasePage {

    protected final Logger log = LogManager.getLogger(getClass());
    protected final WebDriver driver;
    protected final WaitUtils waits;

    protected BasePage(WebDriver driver) {
        this.driver = Objects.requireNonNull(driver, "driver must not be null");
        this.waits = new WaitUtils(driver, Duration.ofSeconds(ConfigReader.getInt("explicit.wait.seconds")));
    }

    // ----- navigation -----

    protected void open(String url) {
        log.info("Opening {}", url);
        driver.get(url);
    }

    /** Opens base.url plus the given path, e.g. openPath("/login"). */
    protected void openPath(String path) {
        String base = ConfigReader.get("base.url");
        String normalizedBase = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        String normalizedPath = path.startsWith("/") ? path : "/" + path;
        open(normalizedBase + normalizedPath);
        awaitApplicationPage();
    }

    private static final int MAX_LOAD_ATTEMPTS = 3;
    private static final Duration OVERLOAD_PAUSE = Duration.ofSeconds(5);

    /**
     * The site sometimes answers "heavy load (queue full)" with an empty page title.
     * Reload until a real page appears, and fail with a clear message if it never does.
     * The overload page is static, so it is recognised at once and reloaded after a short pause
     * instead of waiting the full explicit timeout for a title that will never come.
     */
    private void awaitApplicationPage() {
        for (int attempt = 1; attempt <= MAX_LOAD_ATTEMPTS; attempt++) {
            boolean overloaded;
            try {
                waits.waitUntil("a page title or the overload page", () -> hasTitle() || SiteHealth.isOverloaded(driver));
                if (hasTitle()) {
                    return;
                }
                overloaded = true;
            } catch (TimeoutException e) {
                overloaded = false;
            }
            log.warn("Page not ready (attempt {} of {}{}): {}", attempt, MAX_LOAD_ATTEMPTS,
                    overloaded ? ", site overloaded" : "", driver.getCurrentUrl());
            if (attempt == MAX_LOAD_ATTEMPTS) {
                throw new IllegalStateException(
                        "The site kept answering with an error page: " + driver.getCurrentUrl());
            }
            if (overloaded) {
                pause(OVERLOAD_PAUSE.multipliedBy(attempt));
            }
            driver.navigate().refresh();
            waits.waitForPageLoad();
        }
    }

    private boolean hasTitle() {
        String title = driver.getTitle();
        return title != null && !title.isBlank();
    }

    /** Fixed pause. Only for backing off from an overloaded site; never use it to wait for the page. */
    protected static void pause(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for the site", e);
        }
    }

    public String getTitle() {
        return driver.getTitle();
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }

    protected void waitForPageLoad() {
        waits.waitForPageLoad();
    }

    // ----- element actions (each one waits for the right condition first) -----

    protected void click(By locator) {
        log.debug("Clicking {}", locator);
        waits.waitForClickable(locator).click();
    }

    /** Clears the field and types the text. The text itself is never logged (may be sensitive). */
    protected void type(By locator, String text) {
        log.debug("Typing into {}", locator);
        WebElement element = waits.waitForVisible(locator);
        element.clear();
        element.sendKeys(text);
    }

    protected String getText(By locator) {
        return waits.waitForVisible(locator).getText();
    }

    protected String getDomAttribute(By locator, String name) {
        return waits.waitForPresent(locator).getDomAttribute(name);
    }

    protected String getDomProperty(By locator, String name) {
        return waits.waitForPresent(locator).getDomProperty(name);
    }

    /** Immediate check, does NOT wait: true only if the element exists and is visible right now. */
    protected boolean isDisplayed(By locator) {
        List<WebElement> elements = driver.findElements(locator);
        return !elements.isEmpty() && elements.get(0).isDisplayed();
    }

    /** Immediate lookup, does NOT wait. Returns an empty list when nothing matches. */
    protected List<WebElement> findAll(By locator) {
        return driver.findElements(locator);
    }

    protected void selectByVisibleText(By locator, String text) {
        log.debug("Selecting '{}' in {}", text, locator);
        new Select(waits.waitForVisible(locator)).selectByVisibleText(text);
    }

    protected String getSelectedOptionText(By locator) {
        return new Select(waits.waitForVisible(locator)).getFirstSelectedOption().getText();
    }

    protected void scrollIntoView(By locator) {
        WebElement element = waits.waitForPresent(locator);
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", element);
    }

    /** Last resort for elements a normal click cannot reach. Prefer click(). */
    protected void jsClick(By locator) {
        log.debug("JavaScript click on {}", locator);
        WebElement element = waits.waitForPresent(locator);
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
    }

    /** Waits up to the explicit timeout; true if the element became visible, false otherwise. */
    protected boolean becomesVisible(By locator) {
        try {
            waits.waitForVisible(locator);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    protected void hover(By locator) {
        WebElement element = waits.waitForVisible(locator);
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", element);
        new Actions(driver).moveToElement(element).perform();
    }

    /** Sets a file on an input type=file. Such inputs must not be cleared first. */
    protected void attachFile(By fileInput, Path file) {
        log.debug("Attaching {} to {}", file.getFileName(), fileInput);
        waits.waitForPresent(fileInput).sendKeys(file.toAbsolutePath().toString());
    }

    /** Accepts the next JavaScript confirm or alert and returns its text. */
    protected String acceptAlert() {
        Alert alert = waits.waitForAlert();
        String text = alert.getText();
        alert.accept();
        return text;
    }

    protected void scrollToBottom() {
        ((JavascriptExecutor) driver).executeScript("window.scrollTo(0, document.body.scrollHeight);");
    }

    protected void scrollToTop() {
        ((JavascriptExecutor) driver).executeScript("window.scrollTo(0, 0);");
    }

    protected long scrollPosition() {
        Object y = ((JavascriptExecutor) driver).executeScript("return Math.round(window.pageYOffset);");
        return y instanceof Number n ? n.longValue() : 0;
    }

    /** True if at least part of the element is inside the visible window right now. */
    protected boolean isInViewport(By locator) {
        List<WebElement> elements = driver.findElements(locator);
        if (elements.isEmpty()) {
            return false;
        }
        Object result = ((JavascriptExecutor) driver).executeScript("""
                const r = arguments[0].getBoundingClientRect();
                return r.bottom > 0 && r.top < window.innerHeight && r.width > 0 && r.height > 0;
                """, elements.get(0));
        return Boolean.TRUE.equals(result);
    }
}
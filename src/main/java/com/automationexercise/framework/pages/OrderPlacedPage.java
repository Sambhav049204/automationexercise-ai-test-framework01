package com.automationexercise.framework.pages;

import com.automationexercise.framework.base.BasePage;
import com.automationexercise.framework.driver.DriverFactory;
import com.automationexercise.framework.utils.XPaths;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** The order confirmation page (/payment_done/...), with Download Invoice and Continue (TC24). */
public class OrderPlacedPage extends BasePage {

    private static final By ORDER_PLACED = XPaths.containingText("order placed");
    private static final By CONFIRMED_MESSAGE = XPaths.containingText("your order has been confirmed");
    private static final By DOWNLOAD_INVOICE = By.xpath("//a[contains(normalize-space(),'Download Invoice')]");
    private static final By CONTINUE = By.xpath("//a[@data-qa='continue-button' or normalize-space()='Continue']");

    public OrderPlacedPage(WebDriver driver) {
        super(driver);
    }

    public boolean isOrderPlacedVisible() {
        return becomesVisible(ORDER_PLACED);
    }

    public boolean isConfirmationMessageVisible() {
        return becomesVisible(CONFIRMED_MESSAGE);
    }

    public boolean isDownloadInvoiceVisible() {
        return becomesVisible(DOWNLOAD_INVOICE);
    }

    /**
     * Clicks Download Invoice and waits for a new, completely written file in the download folder.
     *
     * @return the downloaded file
     */
    public Path downloadInvoice() {
        Path directory = DriverFactory.downloadDirectory();
        long startedAt = System.currentTimeMillis() - 1000;
        click(DOWNLOAD_INVOICE);
        Path[] found = new Path[1];
        waits.waitUntil("invoice file in " + directory, () -> {
            Optional<Path> file = newestCompleteFile(directory, startedAt);
            file.ifPresent(f -> found[0] = f);
            return file.isPresent();
        });
        return found[0];
    }

    public HomePage clickContinue() {
        click(CONTINUE);
        waits.waitForUrlPath("/");
        waitForPageLoad();
        return new HomePage(driver);
    }

    private static Optional<Path> newestCompleteFile(Path directory, long notOlderThan) {
        if (!Files.isDirectory(directory)) {
            return Optional.empty();
        }
        try (Stream<Path> files = Files.list(directory)) {
            return files
                    .filter(Files::isRegularFile)
                    // Chrome and Edge write to *.crdownload until the download completes
                    .filter(p -> !p.getFileName().toString().endsWith(".crdownload")
                            && !p.getFileName().toString().endsWith(".tmp"))
                    .filter(p -> lastModified(p) >= notOlderThan)
                    .filter(p -> size(p) > 0)
                    .max(Comparator.comparingLong(OrderPlacedPage::lastModified));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static long lastModified(Path p) {
        try {
            return Files.getLastModifiedTime(p).toMillis();
        } catch (IOException e) {
            return 0;
        }
    }

    private static long size(Path p) {
        try {
            return Files.size(p);
        } catch (IOException e) {
            return 0;
        }
    }
}

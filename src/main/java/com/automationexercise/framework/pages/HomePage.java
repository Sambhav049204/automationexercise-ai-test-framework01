package com.automationexercise.framework.pages;

import com.automationexercise.framework.base.BasePage;
import com.automationexercise.framework.components.HeaderComponent;
import com.automationexercise.framework.components.ProductGridComponent;
import com.automationexercise.framework.components.SidebarComponent;
import com.automationexercise.framework.components.SubscriptionComponent;
import com.automationexercise.framework.utils.XPaths;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** Home page of automationexercise.com. */
public class HomePage extends BasePage {

    // Observed in the home report
    private static final By FEATURES_HEADING = XPaths.tagWithText("h2", "Features Items");
    private static final By RECOMMENDED_HEADING = XPaths.tagWithText("h2", "Recommended Items");
    private static final By RECOMMENDED_ACTIVE_ADD_BUTTONS =
            By.cssSelector("#recommended-item-carousel .item.active a.add-to-cart");
    private static final By SCROLL_UP_ARROW = By.id("scrollUp");
    // The slider text from official test cases 25 and 26 (several slides repeat it; the active one is visible)
    private static final By FULL_FLEDGED_TEXT =
            By.xpath("//div[contains(@class,'item') and contains(@class,'active')]"
                    + "//h2[contains(normalize-space(),'Full-Fledged practice website for Automation Engineers')]");
    private static final By ADDED_TITLE = By.cssSelector("#cartModal .modal-title");
    private static final By VIEW_CART_IN_POPUP = By.cssSelector("#cartModal a[href='/view_cart']");

    public HomePage(WebDriver driver) {
        super(driver);
    }

    public HomePage open() {
        openPath("/");
        waitForPageLoad();
        return this;
    }

    public HeaderComponent header() {
        return new HeaderComponent(driver);
    }

    public SubscriptionComponent subscription() {
        return new SubscriptionComponent(driver);
    }

    public SidebarComponent sidebar() {
        return new SidebarComponent(driver);
    }

    /** The FEATURES ITEMS grid. */
    public ProductGridComponent features() {
        return new ProductGridComponent(driver);
    }

    public boolean isFeaturesHeadingVisible() {
        return isDisplayed(FEATURES_HEADING);
    }

    // ----- recommended items (TC22) -----

    public void scrollToRecommendedItems() {
        scrollIntoView(RECOMMENDED_HEADING);
    }

    public boolean isRecommendedHeadingVisible() {
        return becomesVisible(RECOMMENDED_HEADING);
    }

    /**
     * Clicks Add to cart on the first recommended item currently shown in the carousel and returns its id.
     * The carousel rotates, so the item is chosen at click time.
     */
    public int addFirstVisibleRecommendedItemToCart() {
        scrollToRecommendedItems();
        WebElement button = waits.waitForVisible(RECOMMENDED_ACTIVE_ADD_BUTTONS);
        int productId = Integer.parseInt(button.getDomAttribute("data-product-id"));
        button.click();
        waits.waitForVisible(ADDED_TITLE);
        return productId;
    }

    public CartPage viewCartFromPopup() {
        click(VIEW_CART_IN_POPUP);
        waits.waitForUrlPath("/view_cart");
        waitForPageLoad();
        return new CartPage(driver);
    }

    // ----- scrolling (TC25, TC26) -----

    public void scrollDownToFooter() {
        scrollToBottom();
        waits.waitUntil("page scrolled down", () -> scrollPosition() > 0);
    }

    public void scrollUpWithoutArrow() {
        scrollToTop();
        waits.waitUntil("page scrolled to the top", () -> scrollPosition() == 0);
    }

    public void clickScrollUpArrow() {
        click(SCROLL_UP_ARROW);
        // The arrow animates the scroll
        waits.waitUntil("page scrolled back to the top", () -> scrollPosition() < 100);
    }

    public boolean isScrollUpArrowVisible() {
        return becomesVisible(SCROLL_UP_ARROW);
    }

    /** True if the slider text is inside the visible window (waits for scrolling to settle). */
    public boolean isFullFledgedTextInView() {
        try {
            waits.waitUntil("slider text in view", () -> isInViewport(FULL_FLEDGED_TEXT));
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    public boolean isPageAtTop() {
        return scrollPosition() < 100;
    }
}

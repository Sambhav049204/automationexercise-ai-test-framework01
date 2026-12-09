package com.automationexercise.framework.pages;

import com.automationexercise.framework.base.BasePage;
import com.automationexercise.framework.components.HeaderComponent;
import com.automationexercise.framework.components.ProductGridComponent;
import com.automationexercise.framework.components.SidebarComponent;
import com.automationexercise.framework.components.SubscriptionComponent;
import com.automationexercise.framework.utils.XPaths;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** The "ALL PRODUCTS" page (/products), including product search. */
public class ProductsPage extends BasePage {

    // Observed: h2 with classes "title text-center" holds "ALL PRODUCTS"
    private static final By HEADING = By.cssSelector("div.features_items h2.title.text-center");
    private static final By SEARCH_INPUT = By.id("search_product");
    private static final By SEARCH_BUTTON = By.id("submit_search");
    // Official test case 9 names the heading "SEARCHED PRODUCTS"
    private static final By SEARCH_RESULTS_HEADING = XPaths.containingText("searched products");

    // Observed: every product sits in div.product-image-wrapper; brand counts are spans like "(6)"
    private static final By PRODUCT_CARDS = By.cssSelector("div.product-image-wrapper");
    private static final By BRAND_COUNTS = By.cssSelector("ul.nav.nav-pills.nav-stacked a span.pull-right");

    public ProductsPage(WebDriver driver) {
        super(driver);
    }

    public ProductsPage open() {
        openPath("/products");
        waitForPageLoad();
        return this;
    }

    public HeaderComponent header() {
        return new HeaderComponent(driver);
    }

    public SidebarComponent sidebar() {
        return new SidebarComponent(driver);
    }

    public SubscriptionComponent subscription() {
        return new SubscriptionComponent(driver);
    }

    /** The product cards and the Add to cart pop-up. Also valid on search, category and brand pages. */
    public ProductGridComponent grid() {
        return new ProductGridComponent(driver);
    }

    /**
     * The heading as displayed: "ALL PRODUCTS", "SEARCHED PRODUCTS", or on category and brand pages for
     * example "WOMEN - Dress PRODUCTS" and "BRAND - Polo PRODUCTS" (observed).
     */
    public String headingText() {
        return getText(HEADING);
    }

    public void searchFor(String term) {
        type(SEARCH_INPUT, term);
        click(SEARCH_BUTTON);
        // The search reloads the page as /products?search=TERM; wait so callers never read the old list
        waits.waitForUrlContains("search=");
        waitForPageLoad();
    }

    public boolean hasSearchResultsHeading() {
        try {
            waits.waitForVisible(SEARCH_RESULTS_HEADING);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    /** Number of product cards currently listed (immediate, does not wait). */
    public int productCount() {
        return findAll(PRODUCT_CARDS).size();
    }

    /** Sum of the counts shown next to each brand, for example (6) + (5) + ... */
    public int brandProductTotal() {
        int total = 0;
        for (WebElement count : findAll(BRAND_COUNTS)) {
            total += Integer.parseInt(count.getText().replaceAll("[^0-9]", ""));
        }
        return total;
    }
}
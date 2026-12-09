package com.automationexercise.framework.components;

import com.automationexercise.framework.base.BasePage;
import com.automationexercise.framework.pages.CartPage;
import com.automationexercise.framework.pages.ProductDetailsPage;
import com.automationexercise.framework.utils.WaitUtils;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * The product cards on the home, products, search, category and brand pages, and the "Added!" pop-up
 * that follows Add to cart. Structure observed in the products and home HTML:
 * div.product-image-wrapper > div.productinfo (h2 price, p name, a.add-to-cart[data-product-id]) and a
 * hover overlay (div.product-overlay) holding the same Add to cart link.
 */
public class ProductGridComponent extends BasePage {

    // Main grid only: the home page also has a "recommended items" carousel with its own cards
    private static final String GRID = "div.features_items";
    private static final By CARDS = By.cssSelector(GRID + " div.product-image-wrapper");
    private static final By NAMES = By.cssSelector(GRID + " div.productinfo p");
    private static final By PRICES = By.cssSelector(GRID + " div.productinfo h2");

    // The "Added!" pop-up (#cartModal), observed on the product detail page and in every listing
    private static final By ADDED_TITLE = By.cssSelector("#cartModal .modal-title");
    private static final By CONTINUE_SHOPPING = By.cssSelector("#cartModal button.close-modal");
    private static final By VIEW_CART = By.cssSelector("#cartModal a[href='/view_cart']");
    // Bootstrap adds a backdrop element and a "modal-open" class on body while a pop-up is open
    private static final By MODAL_BACKDROP = By.cssSelector(".modal-backdrop");
    private static final By BODY = By.tagName("body");

    public ProductGridComponent(WebDriver driver) {
        super(driver);
    }

    /** Number of cards in the main grid (immediate). */
    public int count() {
        return findAll(CARDS).size();
    }

    public List<String> names() {
        return texts(NAMES);
    }

    /** Prices as shown, e.g. "Rs. 500". */
    public List<String> prices() {
        return texts(PRICES);
    }

    /** Product ids in the order they are listed, read from the View Product links. */
    public List<Integer> productIds() {
        List<Integer> ids = new ArrayList<>();
        for (WebElement link : findAll(By.cssSelector(GRID + " a[href^='/product_details/']"))) {
            String href = link.getDomAttribute("href");
            ids.add(Integer.parseInt(href.substring(href.lastIndexOf('/') + 1)));
        }
        return ids;
    }

    /** True if every card shows a price, a name, Add to cart and View Product. Returns the problems found. */
    public List<String> incompleteCards() {
        List<String> problems = new ArrayList<>();
        List<WebElement> cards = findAll(CARDS);
        for (int i = 0; i < cards.size(); i++) {
            WebElement card = cards.get(i);
            if (card.findElements(By.cssSelector(".productinfo h2")).isEmpty()) {
                problems.add("card " + (i + 1) + ": no price");
            }
            if (card.findElements(By.cssSelector(".productinfo p")).isEmpty()) {
                problems.add("card " + (i + 1) + ": no name");
            }
            if (card.findElements(By.cssSelector(".productinfo a.add-to-cart")).isEmpty()) {
                problems.add("card " + (i + 1) + ": no Add to cart");
            }
            if (card.findElements(By.cssSelector("a[href^='/product_details/']")).isEmpty()) {
                problems.add("card " + (i + 1) + ": no View Product");
            }
        }
        return problems;
    }

    /** Hovers over the card (TC12), clicks Add to cart in the overlay and waits for the "Added!" pop-up. */
    public void addToCart(int productId) {
        By card = By.xpath("//div[contains(@class,'features_items')]//div[contains(@class,'product-image-wrapper')]"
                + "[.//a[@data-product-id='" + productId + "']]");
        By overlayButton = By.cssSelector(GRID + " .product-overlay a.add-to-cart[data-product-id='" + productId + "']");
        By infoButton = By.cssSelector(GRID + " .productinfo a.add-to-cart[data-product-id='" + productId + "']");
        waitUntilNoPopupOpen();
        hover(card);
        // The overlay slides in over the card on hover and, while moving, intercepts clicks meant for the
        // button underneath (seen in a run). So wait for the overlay's own button and click that one.
        try {
            new WaitUtils(driver, Duration.ofSeconds(3)).waitForClickable(overlayButton).click();
        } catch (TimeoutException | ElementClickInterceptedException e) {
            log.debug("Overlay button for product {} not clickable ({}); using a JavaScript click",
                    productId, e.getClass().getSimpleName());
            jsClick(infoButton);
        }
        waits.waitForVisible(ADDED_TITLE);
    }

    public String addedTitle() {
        return getText(ADDED_TITLE);
    }

    /**
     * Closes the "Added!" pop-up and waits until it is fully gone. The dark backdrop fades out after the
     * pop-up itself; a click during that fade lands on the backdrop, nothing is added and no pop-up appears
     * (seen as retries when two products were added in a row).
     */
    public void continueShopping() {
        click(CONTINUE_SHOPPING);
        waits.waitForInvisible(CONTINUE_SHOPPING);
        waitUntilNoPopupOpen();
    }

    private void waitUntilNoPopupOpen() {
        waits.waitUntil("the pop-up and its backdrop to close",
                () -> findAll(MODAL_BACKDROP).isEmpty() && !String.valueOf(
                        getDomAttribute(BODY, "class")).contains("modal-open"));
    }

    public CartPage viewCart() {
        click(VIEW_CART);
        waits.waitForUrlPath("/view_cart");
        waitForPageLoad();
        return new CartPage(driver);
    }

    public ProductDetailsPage viewProduct(int productId) {
        By link = By.cssSelector(GRID + " a[href='/product_details/" + productId + "']");
        scrollIntoView(link);
        click(link);
        waits.waitForUrlPath("/product_details/" + productId);
        waitForPageLoad();
        return new ProductDetailsPage(driver);
    }

    private List<String> texts(By locator) {
        List<String> out = new ArrayList<>();
        for (WebElement element : findAll(locator)) {
            out.add(element.getText().trim());
        }
        return out;
    }
}

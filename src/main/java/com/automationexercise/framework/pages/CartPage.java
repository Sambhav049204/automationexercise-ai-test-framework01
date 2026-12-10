package com.automationexercise.framework.pages;

import com.automationexercise.framework.api.SiteOverloadedException;
import com.automationexercise.framework.base.BasePage;
import com.automationexercise.framework.components.HeaderComponent;
import com.automationexercise.framework.components.SubscriptionComponent;
import com.automationexercise.framework.config.ConfigReader;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.ScriptTimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** The shopping cart (/view_cart). Locators come from the cart page reports. */
public class CartPage extends BasePage {

    private static final By ROWS = By.cssSelector("#cart_info_table tr[id^='product-']");
    private static final By EMPTY_CART_MESSAGE = By.id("empty_cart");
    private static final By PROCEED_TO_CHECKOUT = By.cssSelector("a.check_out");
    // Guest checkout pop-up (#checkoutModal), observed in the checkout_modal_guest report
    private static final By CHECKOUT_MODAL_TITLE = By.cssSelector("#checkoutModal .modal-title");
    private static final By MODAL_REGISTER_LOGIN = By.cssSelector("#checkoutModal a[href='/login']");
    private static final By MODAL_CONTINUE_ON_CART = By.cssSelector("#checkoutModal button.close-checkout-modal");

    public CartPage(WebDriver driver) {
        super(driver);
    }

    public CartPage open() {
        openPath("/view_cart");
        waitForPageLoad();
        return this;
    }

    /**
     * Puts the products in this browser's cart with the same request the site's Add to cart button sends
     * (GET /add_to_cart/{id}, see the site's static/js/cart.js), then opens the cart. Much faster and steadier
     * than hovering in the product list: use it when adding is setup, not what the test checks.
     */
    public CartPage openWith(int... productIds) {
        // The request must come from a page on the site so it carries this session's cookie
        if (!getCurrentUrl().startsWith(ConfigReader.get("base.url"))) {
            open();
        }
        for (int id : productIds) {
            addThroughSite(id);
        }
        return open();
    }

    private static final int ADD_ATTEMPTS = 3;
    // The request gives up by itself after 20 s, well inside Selenium's 30 s script timeout
    private static final String ADD_SCRIPT = """
            const done = arguments[arguments.length - 1];
            fetch('/add_to_cart/' + arguments[0], {credentials: 'same-origin', signal: AbortSignal.timeout(20000)})
                .then(r => r.text().then(t => done(r.status + ' ' + t.trim().slice(0, 200))))
                .catch(e => done('-1 ' + e));
            """;

    private void addThroughSite(int productId) {
        String answer = "";
        for (int attempt = 1; attempt <= ADD_ATTEMPTS; attempt++) {
            try {
                answer = String.valueOf(((JavascriptExecutor) driver).executeAsyncScript(ADD_SCRIPT, productId));
            } catch (ScriptTimeoutException e) {
                answer = "-1 no answer within the script timeout";
            }
            if (answer.startsWith("200 ") && answer.contains("Added To Cart")) {
                log.debug("Added product {} to the cart", productId);
                return;
            }
            log.warn("Adding product {} failed (attempt {} of {}): {}", productId, attempt, ADD_ATTEMPTS, answer);
            if (attempt < ADD_ATTEMPTS) {
                pause(Duration.ofSeconds(2L * attempt));
            }
        }
        String message = "The site did not add product " + productId + " to the cart: " + answer;
        if (isSiteTrouble(answer)) {
            throw new SiteOverloadedException(message);
        }
        throw new IllegalStateException(message);
    }

    /** No answer, a server error or the HTML overload page: an environment problem, so the test is retried. */
    private static boolean isSiteTrouble(String answer) {
        return answer.startsWith("-1 ") || answer.startsWith("5") || answer.contains("<")
                || answer.toLowerCase(Locale.ROOT).contains("queue full");
    }

    public HeaderComponent header() {
        return new HeaderComponent(driver);
    }

    public SubscriptionComponent subscription() {
        return new SubscriptionComponent(driver);
    }

    public boolean isEmptyMessageVisible() {
        return isDisplayed(EMPTY_CART_MESSAGE);
    }

    public int itemCount() {
        return findAll(ROWS).size();
    }

    /** Product ids in the cart, in row order. */
    public List<Integer> productIds() {
        List<Integer> ids = new ArrayList<>();
        for (WebElement row : findAll(ROWS)) {
            ids.add(Integer.parseInt(row.getDomAttribute("id").substring("product-".length())));
        }
        return ids;
    }

    public boolean hasProduct(int productId) {
        return isDisplayed(row(productId));
    }

    public String nameOf(int productId) {
        return getText(By.cssSelector("#product-" + productId + " td.cart_description h4 a"));
    }

    /** For example "Women > Tops". */
    public String categoryOf(int productId) {
        return getText(By.cssSelector("#product-" + productId + " td.cart_description p"));
    }

    public int priceOf(int productId) {
        return number(getText(By.cssSelector("#product-" + productId + " td.cart_price p")));
    }

    public int quantityOf(int productId) {
        return number(getText(By.cssSelector("#product-" + productId + " td.cart_quantity button")));
    }

    public int totalOf(int productId) {
        return number(getText(By.cssSelector("#product-" + productId + " td.cart_total p.cart_total_price")));
    }

    /** Clicks the X of the row and waits until the row is gone (TC17). */
    public void remove(int productId) {
        click(By.cssSelector("a.cart_quantity_delete[data-product-id='" + productId + "']"));
        waits.waitForInvisible(row(productId));
    }

    /** Waits for the empty-cart message (it appears after the last product is removed). */
    public boolean becomesEmpty() {
        return becomesVisible(EMPTY_CART_MESSAGE);
    }

    public ProductDetailsPage openProductFromCart(int productId) {
        click(By.cssSelector("#product-" + productId + " td.cart_description h4 a"));
        waits.waitForUrlPath("/product_details/" + productId);
        waitForPageLoad();
        return new ProductDetailsPage(driver);
    }

    public boolean isProceedToCheckoutVisible() {
        return isDisplayed(PROCEED_TO_CHECKOUT);
    }

    /** Logged in: goes to /checkout. Use {@link #proceedToCheckoutAsGuest()} when logged out. */
    public CheckoutPage proceedToCheckout() {
        click(PROCEED_TO_CHECKOUT);
        waits.waitForUrlPath("/checkout");
        waitForPageLoad();
        return new CheckoutPage(driver);
    }

    /** Logged out: clicking Proceed To Checkout opens a pop-up offering Register / Login (TC14). */
    public void proceedToCheckoutAsGuest() {
        click(PROCEED_TO_CHECKOUT);
        waits.waitForVisible(CHECKOUT_MODAL_TITLE);
    }

    public boolean isRegisterLoginOfferVisible() {
        return becomesVisible(MODAL_REGISTER_LOGIN);
    }

    public LoginPage clickRegisterLoginInPopup() {
        click(MODAL_REGISTER_LOGIN);
        waits.waitForUrlPath("/login");
        waitForPageLoad();
        return new LoginPage(driver);
    }

    public void continueOnCart() {
        click(MODAL_CONTINUE_ON_CART);
        waits.waitForInvisible(MODAL_CONTINUE_ON_CART);
    }

    private static By row(int productId) {
        return By.cssSelector("#product-" + productId);
    }

    /** Turns "Rs. 500" into 500. */
    static int number(String text) {
        String digits = text.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            throw new IllegalStateException("No number found in '" + text + "'");
        }
        return Integer.parseInt(digits);
    }
}

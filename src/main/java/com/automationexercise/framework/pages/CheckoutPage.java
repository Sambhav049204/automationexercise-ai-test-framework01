package com.automationexercise.framework.pages;

import com.automationexercise.framework.base.BasePage;
import com.automationexercise.framework.utils.XPaths;
import java.util.ArrayList;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** The checkout page (/checkout): Address Details, Review Your Order, comment and Place Order. */
public class CheckoutPage extends BasePage {

    // All observed in the checkout report
    private static final By ADDRESS_DETAILS_HEADING = XPaths.tagWithText("h2", "Address Details");
    private static final By REVIEW_ORDER_HEADING = XPaths.tagWithText("h2", "Review Your Order");
    private static final By DELIVERY_LINES = By.cssSelector("ul#address_delivery li:not(.address_title)");
    private static final By BILLING_LINES = By.cssSelector("ul#address_invoice li:not(.address_title)");
    private static final By ORDER_ROWS = By.cssSelector("tr[id^='product-']");
    private static final By TOTAL_AMOUNT = By.xpath(
            "//tr[.//h4[normalize-space()='Total Amount']]//p[contains(@class,'cart_total_price')]");
    private static final By COMMENT = By.cssSelector("textarea[name='message']");
    private static final By PLACE_ORDER = By.cssSelector("a.check_out[href='/payment']");

    public CheckoutPage(WebDriver driver) {
        super(driver);
    }

    public boolean isAddressDetailsVisible() {
        return becomesVisible(ADDRESS_DETAILS_HEADING);
    }

    public boolean isReviewYourOrderVisible() {
        return becomesVisible(REVIEW_ORDER_HEADING);
    }

    /** Lines of YOUR DELIVERY ADDRESS, e.g. "Mr. Test User", "Example Company", ..., "India", "9000000000". */
    public List<String> deliveryAddress() {
        return lines(DELIVERY_LINES);
    }

    /** Lines of YOUR BILLING ADDRESS. */
    public List<String> billingAddress() {
        return lines(BILLING_LINES);
    }

    public List<Integer> productIds() {
        List<Integer> ids = new ArrayList<>();
        for (WebElement row : findAll(ORDER_ROWS)) {
            ids.add(Integer.parseInt(row.getDomAttribute("id").substring("product-".length())));
        }
        return ids;
    }

    public int quantityOf(int productId) {
        return CartPage.number(getText(By.cssSelector("#product-" + productId + " td.cart_quantity button")));
    }

    public int priceOf(int productId) {
        return CartPage.number(getText(By.cssSelector("#product-" + productId + " td.cart_price p")));
    }

    public int totalOf(int productId) {
        return CartPage.number(getText(By.cssSelector("#product-" + productId + " td.cart_total p.cart_total_price")));
    }

    /** The "Total Amount" of the whole order. */
    public int totalAmount() {
        return CartPage.number(getText(TOTAL_AMOUNT));
    }

    public void enterComment(String comment) {
        scrollIntoView(COMMENT);
        type(COMMENT, comment);
    }

    public PaymentPage placeOrder() {
        scrollIntoView(PLACE_ORDER);
        click(PLACE_ORDER);
        waits.waitForUrlPath("/payment");
        waitForPageLoad();
        return new PaymentPage(driver);
    }

    private List<String> lines(By locator) {
        waits.waitForVisible(locator);
        List<String> out = new ArrayList<>();
        for (WebElement line : findAll(locator)) {
            String text = line.getText().trim();
            if (!text.isEmpty()) {
                out.add(text);
            }
        }
        return out;
    }
}

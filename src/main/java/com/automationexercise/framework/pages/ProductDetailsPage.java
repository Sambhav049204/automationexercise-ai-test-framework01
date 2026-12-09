package com.automationexercise.framework.pages;

import com.automationexercise.framework.base.BasePage;
import com.automationexercise.framework.components.HeaderComponent;
import com.automationexercise.framework.components.SidebarComponent;
import com.automationexercise.framework.components.SubscriptionComponent;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;

/** A product detail page (/product_details/{id}). */
public class ProductDetailsPage extends BasePage {

    // All locators below were observed in the page reports
    private static final By QUANTITY = By.id("quantity");
    private static final By ADD_TO_CART = By.cssSelector("button.cart");
    private static final By ADDED_MODAL_TITLE = By.cssSelector(".modal-title");
    // The "View Cart" link inside the confirmation (the top navigation also links to /view_cart)
    private static final By VIEW_CART_IN_CONFIRMATION =
            By.xpath("//div[contains(@class,'modal-body')]//a[@href='/view_cart']");
    private static final By REVIEW_NAME = By.cssSelector("#review-form #name");
    private static final By REVIEW_EMAIL = By.cssSelector("#review-form #email");
    private static final By REVIEW_TEXT = By.id("review");
    private static final By REVIEW_SUBMIT = By.id("button-review");
    private static final By REVIEW_THANKS = By.cssSelector("#review-section .alert-success");
    private static final By WRITE_REVIEW_TAB = By.cssSelector("a[href='#reviews']");
    private static final By NAME = By.cssSelector("div.product-information h2");
    private static final By CATEGORY = By.xpath("//div[contains(@class,'product-information')]/p[starts-with(normalize-space(),'Category:')]");
    private static final By PRICE = By.cssSelector("div.product-information > span > span");
    private static final By CONTINUE_SHOPPING = By.cssSelector("#cartModal button.close-modal");

    public ProductDetailsPage(WebDriver driver) {
        super(driver);
    }

    public ProductDetailsPage open(int productId) {
        openPath("/product_details/" + productId);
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

    public void setQuantity(int quantity) {
        type(QUANTITY, String.valueOf(quantity));
    }

    public void addToCart() {
        click(ADD_TO_CART);
    }

    public boolean isQuantityAndAddToCartDisplayed() {
        return isDisplayed(QUANTITY) && isDisplayed(ADD_TO_CART);
    }

    /** Waits for the "Added!" confirmation that appears after Add to cart. */
    public boolean isAddedConfirmationVisible() {
        try {
            waits.waitForVisible(ADDED_MODAL_TITLE);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    public String addedConfirmationTitle() {
        return getText(ADDED_MODAL_TITLE);
    }

    /** Clicks "View Cart" in the confirmation and returns the cart page. */
    public CartPage openCartFromConfirmation() {
        click(VIEW_CART_IN_CONFIRMATION);
        waits.waitForUrlContains("/view_cart");
        waitForPageLoad();
        return new CartPage(driver);
    }

    public boolean isReviewFormDisplayed() {
        return isDisplayed(REVIEW_NAME) && isDisplayed(REVIEW_EMAIL)
                && isDisplayed(REVIEW_TEXT) && isDisplayed(REVIEW_SUBMIT);
    }

    // ----- product information (TC8) -----

    public String productName() {
        return getText(NAME);
    }

    /** For example "Category: Women > Tops". */
    public String categoryText() {
        return getText(CATEGORY);
    }

    public int price() {
        return CartPage.number(getText(PRICE));
    }

    /** The text after the label, for example "In Stock". */
    public String availability() {
        return valueAfterLabel("Availability:");
    }

    public String condition() {
        return valueAfterLabel("Condition:");
    }

    public String brand() {
        return valueAfterLabel("Brand:");
    }

    /** The current value of the quantity field (the HTML default is 1). */
    public String quantityValue() {
        return getDomProperty(QUANTITY, "value");
    }

    public void continueShopping() {
        click(CONTINUE_SHOPPING);
        waits.waitForInvisible(CONTINUE_SHOPPING);
    }

    // ----- reviews (TC21) -----

    public boolean isWriteYourReviewVisible() {
        return isDisplayed(WRITE_REVIEW_TAB);
    }

    public void submitReview(String name, String email, String review) {
        scrollIntoView(REVIEW_NAME);
        type(REVIEW_NAME, name);
        type(REVIEW_EMAIL, email);
        type(REVIEW_TEXT, review);
        click(REVIEW_SUBMIT);
    }

    /** The confirmation is shown for about 2 seconds after submitting (observed in the page script). */
    public boolean isReviewThanksVisible() {
        return becomesVisible(REVIEW_THANKS);
    }

    public String reviewThanksText() {
        return getText(REVIEW_THANKS);
    }

    private String valueAfterLabel(String label) {
        String text = getText(By.xpath("//div[contains(@class,'product-information')]//p[b[normalize-space()='"
                + label + "']]"));
        return text.substring(text.indexOf(':') + 1).trim();
    }
}
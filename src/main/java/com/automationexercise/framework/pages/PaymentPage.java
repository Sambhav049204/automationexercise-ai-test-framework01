package com.automationexercise.framework.pages;

import com.automationexercise.framework.base.BasePage;
import com.automationexercise.framework.model.PaymentCard;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** The payment page (/payment). data-qa locators observed in the payment report. */
public class PaymentPage extends BasePage {

    private static final By NAME_ON_CARD = By.cssSelector("[data-qa='name-on-card']");
    private static final By CARD_NUMBER = By.cssSelector("[data-qa='card-number']");
    private static final By CVC = By.cssSelector("[data-qa='cvc']");
    private static final By EXPIRY_MONTH = By.cssSelector("[data-qa='expiry-month']");
    private static final By EXPIRY_YEAR = By.cssSelector("[data-qa='expiry-year']");
    private static final By PAY_BUTTON = By.cssSelector("[data-qa='pay-button']");

    public PaymentPage(WebDriver driver) {
        super(driver);
    }

    public boolean isPaymentFormDisplayed() {
        return becomesVisible(NAME_ON_CARD) && isDisplayed(CARD_NUMBER) && isDisplayed(CVC)
                && isDisplayed(EXPIRY_MONTH) && isDisplayed(EXPIRY_YEAR) && isDisplayed(PAY_BUTTON);
    }

    public void fill(PaymentCard card) {
        type(NAME_ON_CARD, card.nameOnCard());
        type(CARD_NUMBER, card.number());
        type(CVC, card.cvc());
        type(EXPIRY_MONTH, card.expiryMonth());
        type(EXPIRY_YEAR, card.expiryYear());
    }

    /** Clicks Pay and Confirm Order and waits for the order confirmation page. */
    public OrderPlacedPage payAndConfirm() {
        click(PAY_BUTTON);
        waits.waitForUrlContains("/payment_done");
        waitForPageLoad();
        return new OrderPlacedPage(driver);
    }

    /** Clicks Pay and Confirm Order without waiting for any result (for validation checks). */
    public void clickPay() {
        click(PAY_BUTTON);
    }

    public boolean isStillOnPaymentPage() {
        return getCurrentUrl().contains("/payment") && !getCurrentUrl().contains("/payment_done");
    }

    /** The browser's own validation message of the first field, empty when the field is valid. */
    public String nameOnCardValidationMessage() {
        String message = getDomProperty(NAME_ON_CARD, "validationMessage");
        return message == null ? "" : message;
    }
}

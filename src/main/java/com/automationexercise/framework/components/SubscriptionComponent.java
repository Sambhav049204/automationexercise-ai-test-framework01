package com.automationexercise.framework.components;

import com.automationexercise.framework.base.BasePage;
import com.automationexercise.framework.utils.XPaths;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** The footer subscription box. */
public class SubscriptionComponent extends BasePage {

    // The id really is spelled "susbscribe_email" on the site (observed in the page reports)
    private static final By EMAIL = By.id("susbscribe_email");
    private static final By SUBSCRIBE_BUTTON = By.id("subscribe");
    private static final By HEADING = XPaths.tagWithText("h2", "Subscription");
    // Observed in the home HTML: <div id="success-subscribe"><div class="alert-success alert">...</div></div>
    private static final By SUCCESS = By.cssSelector("#success-subscribe .alert-success");

    public SubscriptionComponent(WebDriver driver) {
        super(driver);
    }

    /** Immediate check, does not wait. */
    public boolean isVisible() {
        return isDisplayed(EMAIL) && isDisplayed(SUBSCRIBE_BUTTON);
    }

    public void subscribe(String email) {
        scrollIntoView(EMAIL);
        type(EMAIL, email);
        click(SUBSCRIBE_BUTTON);
    }

    public boolean isHeadingVisible() {
        scrollIntoView(HEADING);
        return isDisplayed(HEADING);
    }

    /** Waits for "You have been successfully subscribed!" (TC10, TC11). */
    public boolean isSuccessVisible() {
        return becomesVisible(SUCCESS);
    }

    public String successText() {
        return getText(SUCCESS);
    }

    /** The browser's own validation message for the email field; empty when the value is valid. */
    public String emailValidationMessage() {
        String message = getDomProperty(EMAIL, "validationMessage");
        return message == null ? "" : message;
    }
}
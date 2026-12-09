package com.automationexercise.framework.pages;

import com.automationexercise.framework.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** The "ACCOUNT CREATED!" (/account_created) and "ACCOUNT DELETED!" (/delete_account) pages. */
public class AccountStatusPage extends BasePage {

    // Observed in the account_created and account_deleted reports
    private static final By ACCOUNT_CREATED = By.cssSelector("h2[data-qa='account-created']");
    private static final By ACCOUNT_DELETED = By.cssSelector("h2[data-qa='account-deleted']");
    private static final By CONTINUE = By.cssSelector("a[data-qa='continue-button']");

    public AccountStatusPage(WebDriver driver) {
        super(driver);
    }

    /** Waits for the heading. */
    public boolean isAccountCreatedVisible() {
        return becomesVisible(ACCOUNT_CREATED);
    }

    /** Waits for the heading. */
    public boolean isAccountDeletedVisible() {
        return becomesVisible(ACCOUNT_DELETED);
    }

    public String accountCreatedText() {
        return getText(ACCOUNT_CREATED);
    }

    public String accountDeletedText() {
        return getText(ACCOUNT_DELETED);
    }

    /** Continue leads to the home page. */
    public HomePage clickContinue() {
        click(CONTINUE);
        waits.waitForUrlPath("/");
        waitForPageLoad();
        return new HomePage(driver);
    }
}

package com.automationexercise.framework.components;

import com.automationexercise.framework.base.BasePage;
import com.automationexercise.framework.pages.AccountStatusPage;
import com.automationexercise.framework.pages.LoginPage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** The top navigation bar, shared by every page. */
public class HeaderComponent extends BasePage {

    // Observed when logged in: <a><i/> Logged in as <b>NAME</b></a>, plus /logout and /delete_account links
    private static final By LOGGED_IN_AS = By.xpath("//ul[contains(@class,'navbar-nav')]//a[contains(.,'Logged in as')]");
    private static final By LOGGED_IN_NAME = By.xpath("//ul[contains(@class,'navbar-nav')]//a[contains(.,'Logged in as')]/b");
    private static final By LOGOUT = By.cssSelector("ul.navbar-nav a[href='/logout']");
    private static final By DELETE_ACCOUNT = By.cssSelector("ul.navbar-nav a[href='/delete_account']");
    private static final By VIDEO_TUTORIALS = By.cssSelector("ul.navbar-nav a[href*='youtube.com']");

    public HeaderComponent(WebDriver driver) {
        super(driver);
    }

    /** Clicks the link and waits until the browser is on exactly that path. */
    public void open(NavLink link) {
        log.info("Opening '{}' from the top navigation", link);
        click(link.locator());
        waits.waitForUrlPath(link.path());
        waitForPageLoad();
    }

    /** Immediate check, does not wait. */
    public boolean isVisible(NavLink link) {
        return isDisplayed(link.locator());
    }

    public boolean isVideoTutorialsVisible() {
        return isDisplayed(VIDEO_TUTORIALS);
    }

    // ----- logged-in state -----

    /** Immediate check, does not wait. */
    public boolean isLoggedIn() {
        return isDisplayed(LOGGED_IN_AS);
    }

    public void waitUntilLoggedIn() {
        waits.waitForVisible(LOGGED_IN_AS);
    }

    /** The name after "Logged in as". */
    public String loggedInName() {
        return getText(LOGGED_IN_NAME);
    }

    public boolean isLogoutVisible() {
        return isDisplayed(LOGOUT);
    }

    public LoginPage logout() {
        click(LOGOUT);
        waits.waitForUrlPath("/login");
        waitForPageLoad();
        return new LoginPage(driver);
    }

    public AccountStatusPage deleteAccount() {
        click(DELETE_ACCOUNT);
        waits.waitForUrlPath("/delete_account");
        waitForPageLoad();
        return new AccountStatusPage(driver);
    }
}

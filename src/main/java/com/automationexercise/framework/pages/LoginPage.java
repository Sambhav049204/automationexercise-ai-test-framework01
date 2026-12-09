package com.automationexercise.framework.pages;

import com.automationexercise.framework.base.BasePage;
import com.automationexercise.framework.components.HeaderComponent;
import com.automationexercise.framework.components.SubscriptionComponent;
import com.automationexercise.framework.model.User;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;

/** The "Login to your account" / "New User Signup!" page (/login). */
public class LoginPage extends BasePage {

    // data-qa attributes observed on the page
    private static final By LOGIN_EMAIL = By.cssSelector("[data-qa='login-email']");
    private static final By LOGIN_PASSWORD = By.cssSelector("[data-qa='login-password']");
    private static final By LOGIN_BUTTON = By.cssSelector("[data-qa='login-button']");
    private static final By SIGNUP_NAME = By.cssSelector("[data-qa='signup-name']");
    private static final By SIGNUP_EMAIL = By.cssSelector("[data-qa='signup-email']");
    private static final By SIGNUP_BUTTON = By.cssSelector("[data-qa='signup-button']");

    // Heading texts observed on the page
    private static final By LOGIN_HEADING = By.xpath("//h2[normalize-space()='Login to your account']");
    private static final By SIGNUP_HEADING = By.xpath("//h2[normalize-space()='New User Signup!']");

    // Message observed after a failed login: a plain <p> inside the login form
    private static final By LOGIN_ERROR =
            By.xpath("//p[normalize-space()='Your email or password is incorrect!']");
    // Official test case 5
    private static final By SIGNUP_ERROR = By.xpath("//p[normalize-space()='Email Address already exist!']");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public LoginPage open() {
        openPath("/login");
        waitForPageLoad();
        return this;
    }

    public HeaderComponent header() {
        return new HeaderComponent(driver);
    }

    public SubscriptionComponent subscription() {
        return new SubscriptionComponent(driver);
    }

    public boolean isLoginHeadingVisible() {
        return isDisplayed(LOGIN_HEADING);
    }

    public boolean isSignupHeadingVisible() {
        return isDisplayed(SIGNUP_HEADING);
    }

    public boolean isLoginFormDisplayed() {
        return isDisplayed(LOGIN_EMAIL) && isDisplayed(LOGIN_PASSWORD) && isDisplayed(LOGIN_BUTTON);
    }

    public boolean isSignupFormDisplayed() {
        return isDisplayed(SIGNUP_NAME) && isDisplayed(SIGNUP_EMAIL) && isDisplayed(SIGNUP_BUTTON);
    }

    public void login(String email, String password) {
        type(LOGIN_EMAIL, email);
        type(LOGIN_PASSWORD, password);
        click(LOGIN_BUTTON);
    }

    public void startSignup(String name, String email) {
        type(SIGNUP_NAME, name);
        type(SIGNUP_EMAIL, email);
        click(SIGNUP_BUTTON);
    }

    /** Waits briefly for the "incorrect" message that follows a failed login. */
    public boolean isLoginErrorVisible() {
        try {
            waits.waitForVisible(LOGIN_ERROR);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    public String loginErrorText() {
        return getText(LOGIN_ERROR);
    }

    /** Waits for the "Email Address already exist!" message that follows a signup with a taken email (TC5). */
    public boolean isSignupErrorVisible() {
        return becomesVisible(SIGNUP_ERROR);
    }

    public String signupErrorText() {
        return getText(SIGNUP_ERROR);
    }

    /** Types the credentials and presses Enter in the password field instead of clicking Login. */
    public void loginWithEnterKey(String email, String password) {
        type(LOGIN_EMAIL, email);
        type(LOGIN_PASSWORD, password + Keys.ENTER);
    }

    /** The type attribute of the password field ("password" means the input is masked). */
    public String passwordFieldType() {
        return getDomAttribute(LOGIN_PASSWORD, "type");
    }

    /** Starts signup and returns the ENTER ACCOUNT INFORMATION page. */
    public SignupPage startSignupFor(User user) {
        startSignup(user.name(), user.email());
        return new SignupPage(driver);
    }
}
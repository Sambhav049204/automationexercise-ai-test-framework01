package com.automationexercise.framework.pages;

import com.automationexercise.framework.base.BasePage;
import com.automationexercise.framework.utils.XPaths;
import java.nio.file.Path;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** The Contact Us page (/contact_us). Locators observed in the contact_us report and HTML. */
public class ContactUsPage extends BasePage {

    private static final By GET_IN_TOUCH = XPaths.tagWithText("h2", "Get In Touch");
    private static final By TESTING_NOTE = XPaths.containingText("below contact form is for testing purpose");
    private static final By NAME = By.cssSelector("[data-qa='name']");
    private static final By EMAIL = By.cssSelector("[data-qa='email']");
    private static final By SUBJECT = By.cssSelector("[data-qa='subject']");
    private static final By MESSAGE = By.cssSelector("[data-qa='message']");
    private static final By UPLOAD = By.cssSelector("input[name='upload_file']");
    private static final By SUBMIT = By.cssSelector("[data-qa='submit-button']");
    private static final By SUCCESS = By.cssSelector("#contact-page .status.alert-success, .contact-form .status.alert-success");
    private static final By HOME_BUTTON = By.cssSelector("a.btn.btn-success[href='/']");
    private static final By FEEDBACK_EMAIL = By.cssSelector(".contact-info a[href^='mailto:']");

    public ContactUsPage(WebDriver driver) {
        super(driver);
    }

    public ContactUsPage open() {
        openPath("/contact_us");
        waitForPageLoad();
        return this;
    }

    public boolean isGetInTouchVisible() {
        return becomesVisible(GET_IN_TOUCH);
    }

    public boolean isTestingNoteVisible() {
        return isDisplayed(TESTING_NOTE);
    }

    public void fill(String name, String email, String subject, String message) {
        type(NAME, name);
        type(EMAIL, email);
        type(SUBJECT, subject);
        type(MESSAGE, message);
    }

    public void attach(Path file) {
        attachFile(UPLOAD, file);
    }

    /** Clicks Submit and accepts the "Press OK to proceed!" confirmation. Returns the dialog text. */
    public String submitAndConfirm() {
        click(SUBMIT);
        return acceptAlert();
    }

    public boolean isSuccessVisible() {
        return becomesVisible(SUCCESS);
    }

    public String successText() {
        return getText(SUCCESS);
    }

    public HomePage clickHome() {
        click(HOME_BUTTON);
        waits.waitForUrlPath("/");
        waitForPageLoad();
        return new HomePage(driver);
    }

    public String feedbackEmail() {
        return getText(FEEDBACK_EMAIL);
    }
}

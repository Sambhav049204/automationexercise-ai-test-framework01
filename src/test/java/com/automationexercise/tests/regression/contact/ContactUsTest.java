package com.automationexercise.tests.regression.contact;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import com.automationexercise.framework.base.BaseTest;
import com.automationexercise.framework.pages.ContactUsPage;
import com.automationexercise.framework.pages.HomePage;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import org.testng.annotations.Test;

public class ContactUsTest extends BaseTest {

    @Test(groups = "regression", description = "CON-001: GET IN TOUCH and the testing-purpose note are shown (TC6)")
    public void contactPageShowsGetInTouch() {
        ContactUsPage page = new ContactUsPage(getDriver()).open();

        assertTrue(page.isGetInTouchVisible(), "GET IN TOUCH is not visible");
        assertTrue(page.isTestingNoteVisible(), "The testing-purpose note is not visible");
    }

    @Test(groups = "regression",
            description = "CON-002 and CON-003: submit the form with a file, see Success, Home returns to the home page (TC6)")
    public void submitContactFormWithFile() throws IOException {
        Path attachment = Files.createTempFile("contact-attachment-", ".txt");
        try {
            Files.writeString(attachment, "Dummy attachment created by an automated test.");
            ContactUsPage page = new ContactUsPage(getDriver()).open();

            page.fill("Test User", "contact.test@example.com", "Automated test", "This is an automated test message.");
            page.attach(attachment);
            page.submitAndConfirm();

            assertTrue(page.isSuccessVisible(), "The success message did not appear");
            assertEquals(page.successText(), "Success! Your details have been submitted successfully.");

            HomePage home = page.clickHome();
            assertEquals(URI.create(home.getCurrentUrl()).getPath(), "/");
        } finally {
            Files.deleteIfExists(attachment);
        }
    }

    @Test(groups = "regression", description = "CON-010: Feedback For Us shows a contact email address")
    public void feedbackSectionShowsEmail() {
        String email = new ContactUsPage(getDriver()).open().feedbackEmail();

        assertTrue(email.matches("[^@\\s]+@[^@\\s]+\\.[a-z]+"), "Not an email address: " + email);
    }
}

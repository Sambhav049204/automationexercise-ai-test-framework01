package com.automationexercise.tests.regression.home;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import com.automationexercise.framework.base.BaseTest;
import com.automationexercise.framework.components.SubscriptionComponent;
import com.automationexercise.framework.pages.CartPage;
import com.automationexercise.framework.pages.ContactUsPage;
import com.automationexercise.framework.pages.HomePage;
import com.automationexercise.framework.pages.LoginPage;
import com.automationexercise.framework.pages.TestCasesPage;
import java.util.UUID;
import org.testng.annotations.Test;

public class SubscriptionSectionTest extends BaseTest {

    private static final String SUCCESS = "You have been successfully subscribed!";

    private static String newEmail() {
        return "subscribe." + UUID.randomUUID() + "@example.com";
    }

    @Test(groups = "regression", description = "SUB-006: the home page shows the subscription box")
    public void homePageShouldShowSubscriptionBox() {
        assertTrue(new HomePage(getDriver()).open().subscription().isVisible(),
                "Subscription box not visible on the home page");
    }

    @Test(groups = "regression", description = "SUB-006: the login page shows the subscription box")
    public void loginPageShouldShowSubscriptionBox() {
        assertTrue(new LoginPage(getDriver()).open().subscription().isVisible(),
                "Subscription box not visible on the login page");
    }

    @Test(groups = "regression", description = "SUB-006: the contact and test cases pages show the subscription box")
    public void contactAndTestCasesPagesShouldShowSubscriptionBox() {
        new ContactUsPage(getDriver()).open();
        assertTrue(new SubscriptionComponent(getDriver()).isVisible(), "Not visible on the contact page");

        new TestCasesPage(getDriver()).open();
        assertTrue(new SubscriptionComponent(getDriver()).isVisible(), "Not visible on the test cases page");
    }

    @Test(groups = "regression", description = "SUB-001: subscribe from the home page footer (TC10)")
    public void subscribeFromHomePage() {
        SubscriptionComponent subscription = new HomePage(getDriver()).open().subscription();
        assertTrue(subscription.isHeadingVisible(), "SUBSCRIPTION heading is not visible");

        subscription.subscribe(newEmail());

        assertTrue(subscription.isSuccessVisible(), "The success message did not appear");
        assertEquals(subscription.successText(), SUCCESS);
    }

    @Test(groups = "regression", description = "SUB-002: subscribe from the cart page footer (TC11)")
    public void subscribeFromCartPage() {
        SubscriptionComponent subscription = new CartPage(getDriver()).open().subscription();
        assertTrue(subscription.isHeadingVisible(), "SUBSCRIPTION heading is not visible");

        subscription.subscribe(newEmail());

        assertTrue(subscription.isSuccessVisible(), "The success message did not appear");
        assertEquals(subscription.successText(), SUCCESS);
    }
}

package com.automationexercise.tests.regression.auth;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import com.automationexercise.framework.base.BaseTest;
import com.automationexercise.framework.model.User;
import com.automationexercise.framework.pages.AccountStatusPage;
import com.automationexercise.framework.pages.HomePage;
import com.automationexercise.framework.pages.LoginPage;
import com.automationexercise.framework.pages.SignupPage;
import org.testng.annotations.Test;

public class RegistrationTest extends BaseTest {

    @Test(groups = {"smoke", "regression"},
            description = "REG-001, REG-007, DEL-001: register through the UI, see Logged in as, delete the account (TC1)")
    public void registerUserEndToEnd() {
        User user = trackForCleanup(User.random());

        SignupPage signup = new LoginPage(getDriver()).open().startSignupFor(user);
        assertTrue(signup.isAccountInformationHeadingVisible(), "ENTER ACCOUNT INFORMATION did not appear");

        AccountStatusPage created = signup.createAccount(user);
        assertTrue(created.isAccountCreatedVisible(), "ACCOUNT CREATED! did not appear");
        assertEquals(created.accountCreatedText(), "ACCOUNT CREATED!");

        HomePage home = created.clickContinue();
        home.header().waitUntilLoggedIn();
        assertEquals(home.header().loggedInName(), user.name());

        AccountStatusPage deleted = home.header().deleteAccount();
        assertTrue(deleted.isAccountDeletedVisible(), "ACCOUNT DELETED! did not appear");
        assertEquals(deleted.accountDeletedText(), "ACCOUNT DELETED!");
        deleted.clickContinue();
    }

    @Test(groups = "regression", description = "REG-003: signup with a registered email shows 'Email Address already exist!' (TC5)")
    public void signupWithExistingEmailShouldShowError() {
        User existing = createUser();

        LoginPage page = new LoginPage(getDriver()).open();
        page.startSignup("Another Name", existing.email());

        assertTrue(page.isSignupErrorVisible(), "The existing-email message did not appear");
        assertEquals(page.signupErrorText(), "Email Address already exist!");
    }

    @Test(groups = "regression", description = "REG-005: both checkboxes on the account form can be selected (TC1)")
    public void newsletterAndOffersCheckboxesCanBeSelected() {
        SignupPage signup = new LoginPage(getDriver()).open().startSignupFor(User.random());
        assertTrue(signup.isAccountInformationHeadingVisible(), "ENTER ACCOUNT INFORMATION did not appear");

        signup.selectNewsletter();
        signup.selectSpecialOffers();

        assertTrue(signup.isNewsletterSelected(), "Newsletter checkbox is not selected");
        assertTrue(signup.isSpecialOffersSelected(), "Special offers checkbox is not selected");
    }

    @Test(groups = "regression", description = "REG-017: the account form carries over the signup name and email")
    public void accountFormShouldCarryOverNameAndEmail() {
        User user = User.random();
        SignupPage signup = new LoginPage(getDriver()).open().startSignupFor(user);
        assertTrue(signup.isAccountInformationHeadingVisible(), "ENTER ACCOUNT INFORMATION did not appear");

        assertEquals(signup.nameValue(), user.name());
        assertEquals(signup.emailValue(), user.email());
    }
}

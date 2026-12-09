package com.automationexercise.tests.regression.auth;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import com.automationexercise.framework.base.BaseTest;
import com.automationexercise.framework.components.HeaderComponent;
import com.automationexercise.framework.components.NavLink;
import com.automationexercise.framework.model.User;
import com.automationexercise.framework.pages.AccountStatusPage;
import com.automationexercise.framework.pages.HomePage;
import com.automationexercise.framework.pages.LoginPage;
import java.net.URI;
import org.testng.annotations.Test;

/** Every test here works on its own account, created through the API and deleted afterwards. */
public class LoginTest extends BaseTest {

    @Test(groups = {"smoke", "regression"},
            description = "LOG-002 and HOM-011: correct credentials show 'Logged in as NAME' (TC2)")
    public void loginWithCorrectCredentialsShowsLoggedInAs() {
        User user = createUser();

        new LoginPage(getDriver()).open().login(user.email(), user.password());

        HeaderComponent header = new HomePage(getDriver()).header();
        header.waitUntilLoggedIn();
        assertEquals(header.loggedInName(), user.name());
    }

    @Test(groups = "regression", description = "LOG-004: a registered email with the wrong password is rejected")
    public void loginWithWrongPasswordShowsError() {
        User user = createUser();
        LoginPage page = new LoginPage(getDriver()).open();

        page.login(user.email(), "wrong-" + user.password());

        assertTrue(page.isLoginErrorVisible(), "The error message did not appear");
        assertEquals(page.loginErrorText(), "Your email or password is incorrect!");
    }

    @Test(groups = "regression", description = "LOG-012: the password field masks what is typed")
    public void passwordFieldShouldBeMasked() {
        assertEquals(new LoginPage(getDriver()).open().passwordFieldType(), "password");
    }

    @Test(groups = "regression", description = "LOG-016: pressing Enter in the password field logs in")
    public void enterKeyShouldSubmitLogin() {
        User user = createUser();

        new LoginPage(getDriver()).open().loginWithEnterKey(user.email(), user.password());

        HeaderComponent header = new HomePage(getDriver()).header();
        header.waitUntilLoggedIn();
        assertEquals(header.loggedInName(), user.name());
    }

    @Test(groups = {"smoke", "regression"},
            description = "OUT-001 and OUT-002: logout goes to the login page and shows Signup / Login again (TC4)")
    public void logoutShouldReturnToLoginPage() {
        createUserAndLogIn();

        LoginPage login = new HomePage(getDriver()).header().logout();

        assertEquals(URI.create(login.getCurrentUrl()).getPath(), "/login");
        assertTrue(login.isLoginHeadingVisible(), "'Login to your account' is not visible after logout");
        HeaderComponent header = login.header();
        assertFalse(header.isLoggedIn(), "'Logged in as' is still shown after logout");
        assertTrue(header.isVisible(NavLink.SIGNUP_LOGIN), "Signup / Login link is not back after logout");
    }

    @Test(groups = "regression",
            description = "DEL-001 and DEL-002: delete a logged-in account; its credentials stop working (TC2)")
    public void deletedAccountCanNoLongerLogIn() {
        User user = createUserAndLogIn();

        AccountStatusPage deleted = new HomePage(getDriver()).header().deleteAccount();
        assertTrue(deleted.isAccountDeletedVisible(), "ACCOUNT DELETED! did not appear");
        deleted.clickContinue();

        LoginPage login = new LoginPage(getDriver()).open();
        login.login(user.email(), user.password());
        assertTrue(login.isLoginErrorVisible(), "Login with deleted credentials did not show the error");
    }
}

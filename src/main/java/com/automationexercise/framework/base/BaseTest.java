package com.automationexercise.framework.base;

import com.automationexercise.framework.api.SiteApi;
import com.automationexercise.framework.driver.DriverManager;
import com.automationexercise.framework.model.User;
import com.automationexercise.framework.pages.HomePage;
import com.automationexercise.framework.pages.LoginPage;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

/**
 * Parent of all UI test classes. Gives every test method its own browser
 * (via the thread-safe DriverManager) and guarantees cleanup of the browser and of any test accounts.
 */
public abstract class BaseTest {

    protected final Logger log = LogManager.getLogger(getClass());

    // One list per test thread: accounts created during the current test, deleted after it
    private static final ThreadLocal<List<User>> USERS_TO_DELETE = ThreadLocal.withInitial(ArrayList::new);

    @BeforeMethod(alwaysRun = true)
    public void setUp(Method method) {
        log.info("START {}.{}", getClass().getSimpleName(), method.getName());
        DriverManager.initDriver();
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {
        log.info("END   {} -> {}", result.getMethod().getMethodName(), statusName(result.getStatus()));
        try {
            deleteTrackedUsers();
        } finally {
            DriverManager.quitDriver();
        }
    }

    protected WebDriver getDriver() {
        return DriverManager.getDriver();
    }

    protected SiteApi api() {
        return new SiteApi();
    }

    /** Creates a fresh account through the API (fast) and deletes it after the test, pass or fail. */
    protected User createUser() {
        User user = trackForCleanup(User.random());
        api().createUserOrFail(user);
        return user;
    }

    /** Creates a fresh account through the API and logs it in through the UI. */
    protected User createUserAndLogIn() {
        User user = createUser();
        new LoginPage(getDriver()).open().login(user.email(), user.password());
        new HomePage(getDriver()).header().waitUntilLoggedIn();
        return user;
    }

    /**
     * Registers an account the test will create through the UI, so it is deleted even if the test fails
     * part-way. Deleting an account that no longer exists is harmless.
     */
    protected User trackForCleanup(User user) {
        USERS_TO_DELETE.get().add(user);
        return user;
    }

    private void deleteTrackedUsers() {
        List<User> users = USERS_TO_DELETE.get();
        if (users.isEmpty()) {
            return;
        }
        SiteApi api = api();
        for (User user : users) {
            api.deleteQuietly(user);
        }
        users.clear();
    }

    private static String statusName(int status) {
        return switch (status) {
            case ITestResult.SUCCESS -> "PASSED";
            case ITestResult.FAILURE -> "FAILED";
            case ITestResult.SKIP -> "SKIPPED";
            default -> "UNKNOWN";
        };
    }
}

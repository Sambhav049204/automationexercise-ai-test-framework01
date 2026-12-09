package com.automationexercise.tests.regression.home;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import com.automationexercise.framework.base.BaseTest;
import com.automationexercise.framework.components.NavLink;
import com.automationexercise.framework.pages.HomePage;
import com.automationexercise.framework.pages.TestCasesPage;
import java.util.List;
import org.testng.annotations.Test;

public class TestCasesPageTest extends BaseTest {

    @Test(groups = "regression", description = "TCP-001 and TCP-002: Test Cases opens the page, which lists 26 cases (TC7)")
    public void testCasesPageListsAllCases() {
        new HomePage(getDriver()).open().header().open(NavLink.TEST_CASES);
        TestCasesPage page = new TestCasesPage(getDriver());

        assertTrue(page.isHeadingVisible(), "TEST CASES heading is not visible");
        List<String> titles = page.caseTitles();
        assertEquals(titles.size(), 26, "Unexpected number of test cases: " + titles);
        assertTrue(titles.get(0).startsWith("Test Case 1:"), "First case: " + titles.get(0));
    }
}

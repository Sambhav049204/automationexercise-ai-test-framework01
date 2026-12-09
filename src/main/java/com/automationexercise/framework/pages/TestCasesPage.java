package com.automationexercise.framework.pages;

import com.automationexercise.framework.base.BasePage;
import com.automationexercise.framework.utils.XPaths;
import java.util.ArrayList;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** The Test Cases page (/test_cases). Each case is an h4.panel-title "Test Case N: ..." (observed). */
public class TestCasesPage extends BasePage {

    private static final By HEADING = XPaths.tagWithText("h2", "Test Cases");
    private static final By CASE_TITLES = By.xpath("//h4[contains(@class,'panel-title')][starts-with(normalize-space(),'Test Case')]");

    public TestCasesPage(WebDriver driver) {
        super(driver);
    }

    public TestCasesPage open() {
        openPath("/test_cases");
        waitForPageLoad();
        return this;
    }

    public boolean isHeadingVisible() {
        return becomesVisible(HEADING);
    }

    public List<String> caseTitles() {
        List<String> titles = new ArrayList<>();
        for (WebElement title : findAll(CASE_TITLES)) {
            titles.add(title.getText().trim());
        }
        return titles;
    }
}

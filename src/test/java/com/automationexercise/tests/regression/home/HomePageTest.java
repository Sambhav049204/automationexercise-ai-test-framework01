package com.automationexercise.tests.regression.home;

import static org.testng.Assert.assertTrue;

import com.automationexercise.framework.base.BaseTest;
import com.automationexercise.framework.pages.HomePage;
import java.util.List;
import org.testng.annotations.Test;

public class HomePageTest extends BaseTest {

    @Test(groups = "regression", description = "HOM-002: the Video Tutorials link is in the top navigation")
    public void videoTutorialsLinkIsVisible() {
        assertTrue(new HomePage(getDriver()).open().header().isVideoTutorialsVisible(),
                "Video Tutorials link is not visible");
    }

    @Test(groups = "regression",
            description = "HOM-005: FEATURES ITEMS lists products with price, name, Add to cart and View Product")
    public void featuresItemsAreComplete() {
        HomePage home = new HomePage(getDriver()).open();

        assertTrue(home.isFeaturesHeadingVisible(), "FEATURES ITEMS heading is not visible");
        assertTrue(home.features().count() > 0, "No products in FEATURES ITEMS");
        List<String> problems = home.features().incompleteCards();
        assertTrue(problems.isEmpty(), "Incomplete product cards: " + problems);
    }

    @Test(groups = "regression", description = "HOM-006: the home sidebar shows Category and Brands")
    public void sidebarShowsCategoryAndBrands() {
        HomePage home = new HomePage(getDriver()).open();

        assertTrue(home.sidebar().isCategoryHeadingVisible(), "Category heading is not visible");
        assertTrue(home.sidebar().isBrandsHeadingVisible(), "Brands heading is not visible");
    }

    @Test(groups = "regression", description = "HOM-007: scrolling down shows RECOMMENDED ITEMS (TC22)")
    public void recommendedItemsAreShown() {
        HomePage home = new HomePage(getDriver()).open();

        home.scrollToRecommendedItems();

        assertTrue(home.isRecommendedHeadingVisible(), "RECOMMENDED ITEMS is not visible");
    }

    @Test(groups = "regression", description = "HOM-009: the scroll-up arrow returns to the top of the page (TC25)")
    public void scrollUpArrowReturnsToTop() {
        HomePage home = new HomePage(getDriver()).open();

        home.scrollDownToFooter();
        assertTrue(home.subscription().isHeadingVisible(), "SUBSCRIPTION is not visible in the footer");
        assertTrue(home.isScrollUpArrowVisible(), "The scroll-up arrow did not appear");

        home.clickScrollUpArrow();

        assertTrue(home.isPageAtTop(), "The page did not scroll back to the top");
        assertTrue(home.isFullFledgedTextInView(), "'Full-Fledged practice website...' is not in view");
    }

    @Test(groups = "regression", description = "HOM-010: scrolling back up without the arrow shows the top text (TC26)")
    public void scrollUpWithoutArrowShowsTopText() {
        HomePage home = new HomePage(getDriver()).open();

        home.scrollDownToFooter();
        assertTrue(home.subscription().isHeadingVisible(), "SUBSCRIPTION is not visible in the footer");

        home.scrollUpWithoutArrow();

        assertTrue(home.isFullFledgedTextInView(), "'Full-Fledged practice website...' is not in view");
    }
}

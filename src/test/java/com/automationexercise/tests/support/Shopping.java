package com.automationexercise.tests.support;

import com.automationexercise.framework.pages.CartPage;
import org.openqa.selenium.WebDriver;

/** Multi-page steps that many tests share. Steps only; assertions stay in the tests. */
public final class Shopping {

    /** Product 1 is "Blue Top", Rs. 500, Women > Tops, brand Polo (observed in reports and the API). */
    public static final int BLUE_TOP = 1;
    /** Product 2 is "Men Tshirt", Rs. 400 (observed in the products list and the API). */
    public static final int MEN_TSHIRT = 2;

    private Shopping() {
    }

    /**
     * Setup step: puts the products in the cart through the site's own add-to-cart request and opens the cart.
     * Tests that check adding itself (hover, pop-up, quantity) use the product pages instead: see CartTest.
     */
    public static CartPage cartWith(WebDriver driver, int... productIds) {
        return new CartPage(driver).openWith(productIds);
    }
}

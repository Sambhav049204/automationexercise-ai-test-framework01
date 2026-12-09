package com.automationexercise.tests.support;

import com.automationexercise.framework.components.ProductGridComponent;
import com.automationexercise.framework.pages.CartPage;
import com.automationexercise.framework.pages.ProductsPage;
import org.openqa.selenium.WebDriver;

/** Multi-page steps that many tests share. Steps only; assertions stay in the tests. */
public final class Shopping {

    /** Product 1 is "Blue Top", Rs. 500, Women > Tops, brand Polo (observed in reports and the API). */
    public static final int BLUE_TOP = 1;
    /** Product 2 is "Men Tshirt", Rs. 400 (observed in the products list and the API). */
    public static final int MEN_TSHIRT = 2;

    private Shopping() {
    }

    /** Adds the products from the ALL PRODUCTS list (hover, Add to cart, Continue Shopping) and opens the cart. */
    public static CartPage addToCartFromProductsPage(WebDriver driver, int... productIds) {
        ProductGridComponent grid = new ProductsPage(driver).open().grid();
        for (int id : productIds) {
            grid.addToCart(id);
            grid.continueShopping();
        }
        return new CartPage(driver).open();
    }
}

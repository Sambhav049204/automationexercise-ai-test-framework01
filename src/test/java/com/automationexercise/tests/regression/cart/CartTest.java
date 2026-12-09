package com.automationexercise.tests.regression.cart;

import static com.automationexercise.tests.support.Shopping.BLUE_TOP;
import static com.automationexercise.tests.support.Shopping.MEN_TSHIRT;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import com.automationexercise.framework.base.BaseTest;
import com.automationexercise.framework.components.NavLink;
import com.automationexercise.framework.components.ProductGridComponent;
import com.automationexercise.framework.model.User;
import com.automationexercise.framework.pages.CartPage;
import com.automationexercise.framework.pages.HomePage;
import com.automationexercise.framework.pages.LoginPage;
import com.automationexercise.framework.pages.ProductDetailsPage;
import com.automationexercise.framework.pages.ProductsPage;
import com.automationexercise.tests.support.Shopping;
import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.testng.annotations.Test;

public class CartTest extends BaseTest {

    private CartPage addFirstProductToCart(int quantity) {
        ProductDetailsPage details = new ProductDetailsPage(getDriver()).open(BLUE_TOP);
        details.setQuantity(quantity);
        details.addToCart();
        assertTrue(details.isAddedConfirmationVisible(), "The Added! confirmation did not appear");
        return details.openCartFromConfirmation();
    }

    @Test(groups = "regression", description = "PDT-005 and ADD-005: quantity 4 is reflected in the cart (TC13)")
    public void productAddedWithQuantityFourShouldShowQuantityFourInCart() {
        CartPage cart = addFirstProductToCart(4);

        assertTrue(cart.hasProduct(BLUE_TOP), "The product is not in the cart");
        assertEquals(cart.nameOf(BLUE_TOP), "Blue Top");
        assertEquals(cart.quantityOf(BLUE_TOP), 4);
    }

    @Test(groups = "regression", description = "ADD-004: the line total equals price times quantity")
    public void cartLineTotalShouldEqualPriceTimesQuantity() {
        CartPage cart = addFirstProductToCart(3);

        int price = cart.priceOf(BLUE_TOP);
        int quantity = cart.quantityOf(BLUE_TOP);

        assertEquals(quantity, 3);
        assertEquals(cart.totalOf(BLUE_TOP), price * quantity);
    }

    @Test(groups = "regression", description = "CRT-002: a new session shows an empty cart")
    public void newSessionShouldShowEmptyCart() {
        CartPage cart = new CartPage(getDriver()).open();

        assertEquals(cart.itemCount(), 0, "The cart should have no items");
        assertTrue(cart.isEmptyMessageVisible(), "The empty-cart message is not visible");
    }

    @Test(groups = {"smoke", "regression"},
            description = "ADD-001 to ADD-004: hover, add two products, both are in the cart with price, quantity, total (TC12)")
    public void addTwoProductsFromListing() {
        ProductGridComponent grid = new ProductsPage(getDriver()).open().grid();

        grid.addToCart(BLUE_TOP);
        assertTrue("Added!".equalsIgnoreCase(grid.addedTitle()), "Unexpected pop-up title: " + grid.addedTitle());
        grid.continueShopping();
        grid.addToCart(MEN_TSHIRT);
        CartPage cart = grid.viewCart();

        assertEquals(cart.productIds(), List.of(BLUE_TOP, MEN_TSHIRT));
        for (int id : List.of(BLUE_TOP, MEN_TSHIRT)) {
            assertEquals(cart.quantityOf(id), 1, "Quantity of product " + id);
            assertEquals(cart.totalOf(id), cart.priceOf(id), "Total of product " + id);
        }
        assertEquals(cart.priceOf(BLUE_TOP), 500);
        assertEquals(cart.priceOf(MEN_TSHIRT), 400);
    }

    @Test(groups = {"smoke", "regression"}, description = "RMV-001: the X button removes the product (TC17)")
    public void removeProductFromCart() {
        CartPage cart = Shopping.addToCartFromProductsPage(getDriver(), BLUE_TOP);
        assertTrue(cart.hasProduct(BLUE_TOP), "Setup failed: product not in cart");

        cart.remove(BLUE_TOP);

        assertFalse(cart.hasProduct(BLUE_TOP), "The product is still in the cart");
    }

    @Test(groups = "regression", description = "RMV-002: removing one of two products keeps the other")
    public void removeOneOfTwoProductsKeepsTheOther() {
        CartPage cart = Shopping.addToCartFromProductsPage(getDriver(), BLUE_TOP, MEN_TSHIRT);

        cart.remove(BLUE_TOP);

        assertEquals(cart.productIds(), List.of(MEN_TSHIRT));
        assertEquals(cart.totalOf(MEN_TSHIRT), cart.priceOf(MEN_TSHIRT) * cart.quantityOf(MEN_TSHIRT));
    }

    @Test(groups = "regression", description = "RMV-003 and RMV-004: removing the last product empties the cart, also after refresh")
    public void removingLastProductEmptiesCart() {
        CartPage cart = Shopping.addToCartFromProductsPage(getDriver(), BLUE_TOP);

        cart.remove(BLUE_TOP);

        assertTrue(cart.becomesEmpty(), "The empty-cart message did not appear");
        cart.open();
        assertEquals(cart.itemCount(), 0, "The removed product came back after reloading");
    }

    @Test(groups = "regression", description = "CRT-001: Cart in the navigation opens the cart page (TC14)")
    public void cartLinkOpensCartPage() {
        new HomePage(getDriver()).open().header().open(NavLink.CART);

        assertEquals(URI.create(getDriver().getCurrentUrl()).getPath(), "/view_cart");
    }

    @Test(groups = "regression",
            description = "CRT-004 and CRT-005: logged out, Proceed To Checkout offers Register / Login (TC14)")
    public void guestCheckoutOffersRegisterOrLogin() {
        CartPage cart = Shopping.addToCartFromProductsPage(getDriver(), BLUE_TOP);
        assertTrue(cart.isProceedToCheckoutVisible(), "Proceed To Checkout is not visible");

        cart.proceedToCheckoutAsGuest();

        assertTrue(cart.isRegisterLoginOfferVisible(), "Register / Login was not offered");
        LoginPage login = cart.clickRegisterLoginInPopup();
        assertTrue(login.isLoginHeadingVisible(), "The login page did not open");
    }

    @Test(groups = "regression", description = "CRT-006: a product name in the cart links to its detail page")
    public void productNameInCartOpensDetails() {
        CartPage cart = Shopping.addToCartFromProductsPage(getDriver(), BLUE_TOP);

        ProductDetailsPage details = cart.openProductFromCart(BLUE_TOP);

        assertEquals(details.productName(), "Blue Top");
    }

    @Test(groups = "regression", description = "CRT-003: cart contents persist while navigating between pages")
    public void cartPersistsAcrossPages() {
        Shopping.addToCartFromProductsPage(getDriver(), BLUE_TOP, MEN_TSHIRT);

        new HomePage(getDriver()).open();
        new ProductDetailsPage(getDriver()).open(3);
        CartPage cart = new CartPage(getDriver()).open();

        assertEquals(cart.productIds(), List.of(BLUE_TOP, MEN_TSHIRT));
    }

    @Test(groups = "regression", description = "ADD-007: add a recommended item and see it in the cart (TC22)")
    public void addRecommendedItemToCart() {
        HomePage home = new HomePage(getDriver()).open();
        assertTrue(home.isRecommendedHeadingVisible(), "RECOMMENDED ITEMS is not visible");

        int productId = home.addFirstVisibleRecommendedItemToCart();
        CartPage cart = home.viewCartFromPopup();

        assertTrue(cart.hasProduct(productId), "Recommended product " + productId + " is not in the cart");
    }

    @Test(groups = "regression",
            description = "ADD-009, SRC-009, SRC-010, ADD-012, LOG-013: searched products stay in the cart after login (TC20)")
    public void searchedProductsStayInCartAfterLogin() {
        User user = createUser();
        ProductsPage products = new ProductsPage(getDriver()).open();
        products.searchFor("Jeans");
        List<Integer> found = products.grid().productIds();
        assertFalse(found.isEmpty(), "Search for Jeans found nothing");

        for (int id : found) {
            products.grid().addToCart(id);
            products.grid().continueShopping();
        }
        CartPage cart = new CartPage(getDriver()).open();
        assertEquals(new TreeSet<>(cart.productIds()), new TreeSet<>(found), "Cart before login");

        new LoginPage(getDriver()).open().login(user.email(), user.password());
        new HomePage(getDriver()).header().waitUntilLoggedIn();
        cart.open();

        Set<Integer> afterLogin = new TreeSet<>(cart.productIds());
        assertEquals(afterLogin, new TreeSet<>(found), "Cart after login");
    }
}

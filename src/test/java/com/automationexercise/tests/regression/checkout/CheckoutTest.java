package com.automationexercise.tests.regression.checkout;

import static com.automationexercise.tests.support.Shopping.BLUE_TOP;
import static com.automationexercise.tests.support.Shopping.MEN_TSHIRT;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import com.automationexercise.framework.base.BaseTest;
import com.automationexercise.framework.driver.DriverFactory;
import com.automationexercise.framework.model.AccountDetails;
import com.automationexercise.framework.model.PaymentCard;
import com.automationexercise.framework.model.User;
import com.automationexercise.framework.pages.AccountStatusPage;
import com.automationexercise.framework.pages.CartPage;
import com.automationexercise.framework.pages.CheckoutPage;
import com.automationexercise.framework.pages.HomePage;
import com.automationexercise.framework.pages.LoginPage;
import com.automationexercise.framework.pages.OrderPlacedPage;
import com.automationexercise.framework.pages.PaymentPage;
import com.automationexercise.tests.support.Shopping;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.testng.annotations.Test;

/** Full purchase flows. Every order uses a fresh account (deleted afterwards) and a dummy card. */
public class CheckoutTest extends BaseTest {

    private static final String COMMENT = "Automated test order, please ignore.";

    /** Checkout, comment, Place Order, pay, and confirm. Returns the confirmation page. */
    private OrderPlacedPage checkoutAndPay(CartPage cart) {
        CheckoutPage checkout = cart.proceedToCheckout();
        assertTrue(checkout.isAddressDetailsVisible(), "Address Details is not visible");
        assertTrue(checkout.isReviewYourOrderVisible(), "Review Your Order is not visible");
        checkout.enterComment(COMMENT);

        PaymentPage payment = checkout.placeOrder();
        assertTrue(payment.isPaymentFormDisplayed(), "The payment form is not shown");
        payment.fill(PaymentCard.dummy());
        OrderPlacedPage placed = payment.payAndConfirm();
        assertTrue(placed.isOrderPlacedVisible(), "ORDER PLACED! did not appear");
        return placed;
    }

    @Test(groups = "regression",
            description = "CHK-003, CHK-001, CHK-002, PAY-001, PAY-002: register during checkout, then pay (TC14)")
    public void placeOrderRegisteringDuringCheckout() {
        User user = trackForCleanup(User.random());
        CartPage cart = Shopping.addToCartFromProductsPage(getDriver(), BLUE_TOP);

        cart.proceedToCheckoutAsGuest();
        LoginPage login = cart.clickRegisterLoginInPopup();
        AccountStatusPage created = login.startSignupFor(user).createAccount(user);
        assertTrue(created.isAccountCreatedVisible(), "ACCOUNT CREATED! did not appear");
        HomePage home = created.clickContinue();
        home.header().waitUntilLoggedIn();
        assertEquals(home.header().loggedInName(), user.name());

        checkoutAndPay(cart.open());

        AccountStatusPage deleted = new HomePage(getDriver()).header().deleteAccount();
        assertTrue(deleted.isAccountDeletedVisible(), "ACCOUNT DELETED! did not appear");
    }

    @Test(groups = {"smoke", "regression"},
            description = "CHK-004, REG-001, PAY-002, ORD-001: register first, then add products, checkout and pay (TC15)")
    public void placeOrderRegisteringBeforeCheckout() {
        User user = trackForCleanup(User.random());
        AccountStatusPage created = new LoginPage(getDriver()).open().startSignupFor(user).createAccount(user);
        assertTrue(created.isAccountCreatedVisible(), "ACCOUNT CREATED! did not appear");
        created.clickContinue().header().waitUntilLoggedIn();

        CartPage cart = Shopping.addToCartFromProductsPage(getDriver(), BLUE_TOP, MEN_TSHIRT);
        OrderPlacedPage placed = checkoutAndPay(cart);
        assertTrue(placed.isConfirmationMessageVisible(), "The confirmation message is not visible");

        AccountStatusPage deleted = new HomePage(getDriver()).header().deleteAccount();
        assertTrue(deleted.isAccountDeletedVisible(), "ACCOUNT DELETED! did not appear");
    }

    @Test(groups = "regression", description = "CHK-005: log in first, then add products, checkout and pay (TC16)")
    public void placeOrderLoggingInBeforeCheckout() {
        createUserAndLogIn();

        CartPage cart = Shopping.addToCartFromProductsPage(getDriver(), BLUE_TOP);
        checkoutAndPay(cart);
    }

    @Test(groups = "regression",
            description = "ADR-001, ADR-002, ADR-003: delivery and billing address equal the registered address (TC23)")
    public void checkoutShowsRegisteredAddress() {
        User user = createUserAndLogIn();
        CheckoutPage checkout = Shopping.addToCartFromProductsPage(getDriver(), BLUE_TOP).proceedToCheckout();

        AccountDetails d = user.details();
        List<String> expectedParts = List.of(
                d.firstName() + " " + d.lastName(), d.company(), d.address1(), d.address2(),
                d.city() + " " + d.state() + " " + d.zipcode(), user.country(), d.mobileNumber());
        assertContainsAll(checkout.deliveryAddress(), expectedParts, "delivery address");
        assertContainsAll(checkout.billingAddress(), expectedParts, "billing address");
    }

    @Test(groups = "regression",
            description = "CHK-006 and CHK-010: the order review matches the cart, and the total is the sum of the lines")
    public void orderReviewMatchesCart() {
        createUserAndLogIn();
        CartPage cart = Shopping.addToCartFromProductsPage(getDriver(), BLUE_TOP, MEN_TSHIRT);
        List<Integer> cartIds = cart.productIds();
        int cartSum = 0;
        for (int id : cartIds) {
            cartSum += cart.totalOf(id);
        }

        CheckoutPage checkout = cart.proceedToCheckout();

        assertEquals(checkout.productIds(), cartIds);
        int lineSum = 0;
        for (int id : cartIds) {
            assertEquals(checkout.totalOf(id), checkout.priceOf(id) * checkout.quantityOf(id), "Line " + id);
            lineSum += checkout.totalOf(id);
        }
        assertEquals(lineSum, cartSum, "Checkout lines differ from the cart");
        assertEquals(checkout.totalAmount(), lineSum, "Total Amount is not the sum of the lines");
    }

    @Test(groups = "regression",
            description = "ORD-001, ORD-002, ORD-003, ORD-004: download the invoice, continue, and the cart is empty (TC24)")
    public void downloadInvoiceAfterOrder() throws IOException {
        createUserAndLogIn();
        OrderPlacedPage placed = checkoutAndPay(Shopping.addToCartFromProductsPage(getDriver(), BLUE_TOP));
        assertTrue(placed.isDownloadInvoiceVisible(), "Download Invoice is not visible");

        // Chrome does not reliably finish automated downloads in incognito, so the file is only checked
        // in normal mode. Everything else in this test still runs.
        if (DriverFactory.isIncognito()) {
            log.warn("Invoice download not checked: browser is in incognito mode");
        } else {
            Path invoice = placed.downloadInvoice();
            try {
                assertTrue(Files.size(invoice) > 0, "The invoice file is empty: " + invoice);
            } finally {
                Files.deleteIfExists(invoice);
            }
        }

        placed.clickContinue();
        CartPage cart = new CartPage(getDriver()).open();
        assertEquals(cart.itemCount(), 0, "The cart is not empty after the order");
    }

    private static void assertContainsAll(List<String> lines, List<String> expectedParts, String what) {
        String joined = String.join(" | ", lines);
        for (String part : expectedParts) {
            assertTrue(joined.contains(part), "The " + what + " does not contain '" + part + "': " + joined);
        }
    }
}

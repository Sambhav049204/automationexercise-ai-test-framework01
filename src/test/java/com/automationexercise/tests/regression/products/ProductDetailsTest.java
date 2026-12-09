package com.automationexercise.tests.regression.products;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import com.automationexercise.framework.base.BaseTest;
import com.automationexercise.framework.components.ProductGridComponent;
import com.automationexercise.framework.pages.ProductDetailsPage;
import com.automationexercise.framework.pages.ProductsPage;
import java.net.URI;
import org.testng.annotations.Test;

public class ProductDetailsTest extends BaseTest {

    private static final int FIRST_PRODUCT_ID = 1; // /product_details/1 was observed on the site

    @Test(groups = "regression", description = "Detail page shows quantity, Add to cart and the review form")
    public void shouldShowQuantityAddToCartAndReviewForm() {
        ProductDetailsPage page = new ProductDetailsPage(getDriver()).open(FIRST_PRODUCT_ID);

        assertTrue(page.isQuantityAndAddToCartDisplayed(), "Quantity or Add to cart is not visible");
        assertTrue(page.isReviewFormDisplayed(), "Review form fields are not all visible");
    }

    @Test(groups = "regression", description = "ADD-008 and PDT-012: Add to cart shows the Added! confirmation")
    public void addingProductShouldShowConfirmation() {
        ProductDetailsPage page = new ProductDetailsPage(getDriver()).open(FIRST_PRODUCT_ID);

        page.setQuantity(4);
        page.addToCart();

        assertTrue(page.isAddedConfirmationVisible(), "The Added! confirmation did not appear");
        assertTrue("Added!".equalsIgnoreCase(page.addedConfirmationTitle()),
                "Unexpected confirmation title: " + page.addedConfirmationTitle());
    }

    @Test(groups = {"smoke", "regression"},
            description = "PDT-001: View Product on the first product opens its detail page (TC8)")
    public void viewProductOpensDetailPage() {
        ProductGridComponent grid = new ProductsPage(getDriver()).open().grid();
        int firstId = grid.productIds().get(0);

        ProductDetailsPage details = grid.viewProduct(firstId);

        assertEquals(URI.create(details.getCurrentUrl()).getPath(), "/product_details/" + firstId);
        assertTrue(details.isQuantityAndAddToCartDisplayed(), "The detail page did not load");
    }

    @Test(groups = "regression",
            description = "PDT-002: detail page shows name, category, price, availability, condition and brand (TC8)")
    public void detailPageShowsProductInformation() {
        ProductDetailsPage page = new ProductDetailsPage(getDriver()).open(FIRST_PRODUCT_ID);

        // Values for product 1 observed in the product_details_first report and in API 1
        assertEquals(page.productName(), "Blue Top");
        assertEquals(page.categoryText(), "Category: Women > Tops");
        assertEquals(page.price(), 500);
        assertEquals(page.availability(), "In Stock");
        assertEquals(page.condition(), "New");
        assertEquals(page.brand(), "Polo");
    }

    @Test(groups = "regression", description = "PDT-003: name and price on the detail page match the listing")
    public void detailMatchesListing() {
        ProductGridComponent grid = new ProductsPage(getDriver()).open().grid();
        int id = grid.productIds().get(0);
        String listedName = grid.names().get(0);
        String listedPrice = grid.prices().get(0);

        ProductDetailsPage details = grid.viewProduct(id);

        assertEquals(details.productName(), listedName);
        assertEquals("Rs. " + details.price(), listedPrice);
    }

    @Test(groups = "regression", description = "PDT-004: the quantity field starts at 1")
    public void defaultQuantityIsOne() {
        assertEquals(new ProductDetailsPage(getDriver()).open(FIRST_PRODUCT_ID).quantityValue(), "1");
    }

    @Test(groups = "regression",
            description = "PDT-007 and PDT-008: write a review and see 'Thank you for your review.' (TC21)")
    public void submitReviewShowsThanks() {
        ProductDetailsPage page = new ProductDetailsPage(getDriver()).open(FIRST_PRODUCT_ID);
        assertTrue(page.isWriteYourReviewVisible(), "WRITE YOUR REVIEW is not visible");

        page.submitReview("Test User", "review.test@example.com", "Automated test review.");

        assertTrue(page.isReviewThanksVisible(), "The thank-you message did not appear");
        assertEquals(page.reviewThanksText(), "Thank you for your review.");
    }
}

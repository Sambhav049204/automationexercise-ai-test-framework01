package com.automationexercise.tests.regression.products;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import com.automationexercise.framework.api.ApiResponse;
import com.automationexercise.framework.base.BaseTest;
import com.automationexercise.framework.pages.ProductsPage;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.testng.annotations.Test;

public class ProductListingTest extends BaseTest {

    @Test(groups = "regression", description = "PRD-005 and BRD-004: product count equals the sum of the brand counts")
    public void productCountShouldMatchSumOfBrandCounts() {
        ProductsPage page = new ProductsPage(getDriver()).open();

        int products = page.productCount();

        assertTrue(products > 0, "No products are listed");
        assertEquals(products, page.brandProductTotal(), "Product count differs from the sum of the brand counts");
    }

    @Test(groups = "regression", description = "SRC-001: searching narrows the product list")
    public void searchShouldNarrowTheProductList() {
        ProductsPage page = new ProductsPage(getDriver()).open();
        int allProducts = page.productCount();

        page.searchFor("Top");

        assertTrue(page.hasSearchResultsHeading(), "SEARCHED PRODUCTS heading did not appear");
        int found = page.productCount();
        assertTrue(found > 0 && found < allProducts,
                "Expected between 1 and " + (allProducts - 1) + " results but found " + found);
    }

    @Test(groups = "regression", description = "PRD-002: every listed product shows price, name, Add to cart and View Product")
    public void everyProductCardIsComplete() {
        List<String> problems = new ProductsPage(getDriver()).open().grid().incompleteCards();

        assertTrue(problems.isEmpty(), "Incomplete product cards: " + problems);
    }

    @Test(groups = "regression", description = "PRD-004: prices are shown in Rs. and are positive")
    public void pricesAreInRupeesAndPositive() {
        List<String> prices = new ProductsPage(getDriver()).open().grid().prices();

        assertTrue(!prices.isEmpty(), "No prices found");
        for (String price : prices) {
            assertTrue(price.matches("Rs\\. [1-9][0-9]*"), "Unexpected price format: " + price);
        }
    }

    @Test(groups = "regression",
            description = "SRC-002: the search results are exactly the products the site's search API returns (TC9)")
    public void searchResultsMatchSearchApi() {
        ProductsPage page = new ProductsPage(getDriver()).open();

        page.searchFor("Top");

        assertTrue(page.hasSearchResultsHeading(), "SEARCHED PRODUCTS heading did not appear");
        Set<Integer> shown = new TreeSet<>(page.grid().productIds());
        Set<Integer> expected = new TreeSet<>();
        ApiResponse api = api().searchProduct("Top");
        for (JsonNode product : api.body().path("products")) {
            expected.add(product.path("id").asInt());
        }
        assertEquals(shown, expected, "UI search results differ from API 5 results");
    }

    @Test(groups = "regression", description = "SRC-004: search is case-insensitive")
    public void searchIsCaseInsensitive() {
        ProductsPage page = new ProductsPage(getDriver()).open();
        page.searchFor("top");
        Set<Integer> lower = new TreeSet<>(page.grid().productIds());

        page.searchFor("TOP");
        Set<Integer> upper = new TreeSet<>(page.grid().productIds());

        assertTrue(!lower.isEmpty(), "No results for 'top'");
        assertEquals(upper, lower, "Results differ between 'TOP' and 'top'");
    }

    @Test(groups = "regression",
            description = "SRC-005: a search with no matches shows SEARCHED PRODUCTS and no products")
    public void searchWithNoMatchesShowsEmptyList() {
        ProductsPage page = new ProductsPage(getDriver()).open();

        page.searchFor("zzzzzzzzzz");

        // Observed in the search_no_results report: the heading stays, the grid is empty
        assertTrue(page.hasSearchResultsHeading(), "SEARCHED PRODUCTS heading did not appear");
        assertEquals(page.productCount(), 0, "Expected no products");
    }
}

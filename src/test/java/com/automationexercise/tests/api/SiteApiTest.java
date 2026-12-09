package com.automationexercise.tests.api;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import com.automationexercise.framework.api.ApiResponse;
import com.automationexercise.framework.api.SiteApi;
import com.automationexercise.framework.model.User;
import com.fasterxml.jackson.databind.JsonNode;
import org.testng.annotations.Test;

/**
 * The 14 practice APIs listed on /api_list. No browser is needed. Expected codes and messages were
 * checked against the live site. Note: the HTTP status is always 200; the outcome is in "responseCode".
 */
public class SiteApiTest {

    private final SiteApi api = new SiteApi();

    @Test(groups = {"api", "regression"}, description = "API 1: GET productsList returns all products")
    public void getAllProducts() {
        ApiResponse response = api.productsList();

        assertEquals(response.responseCode(), 200);
        JsonNode products = response.body().path("products");
        assertTrue(products.size() > 0, "No products returned");
        JsonNode first = products.get(0);
        assertEquals(first.path("id").asInt(), 1);
        assertEquals(first.path("name").asText(), "Blue Top");
        assertEquals(first.path("price").asText(), "Rs. 500");
    }

    @Test(groups = {"api", "regression"}, description = "API 2: POST productsList is not supported (405)")
    public void postToProductsListIsRejected() {
        ApiResponse response = api.postProductsList();

        assertEquals(response.responseCode(), 405);
        assertEquals(response.message(), "This request method is not supported.");
    }

    @Test(groups = {"api", "regression"}, description = "API 3: GET brandsList returns brands")
    public void getAllBrands() {
        ApiResponse response = api.brandsList();

        assertEquals(response.responseCode(), 200);
        assertTrue(response.body().path("brands").size() > 0, "No brands returned");
    }

    @Test(groups = {"api", "regression"}, description = "API 4: PUT brandsList is not supported (405)")
    public void putToBrandsListIsRejected() {
        ApiResponse response = api.putBrandsList();

        assertEquals(response.responseCode(), 405);
        assertEquals(response.message(), "This request method is not supported.");
    }

    @Test(groups = {"api", "regression"}, description = "API 5: POST searchProduct returns matching products")
    public void searchProduct() {
        ApiResponse response = api.searchProduct("top");

        assertEquals(response.responseCode(), 200);
        assertTrue(response.body().path("products").size() > 0, "No products found for 'top'");
    }

    @Test(groups = {"api", "regression"}, description = "API 6: POST searchProduct without the parameter is a bad request")
    public void searchProductWithoutParameter() {
        ApiResponse response = api.searchProduct(null);

        assertEquals(response.responseCode(), 400);
        assertEquals(response.message(), "Bad request, search_product parameter is missing in POST request.");
    }

    @Test(groups = {"api", "regression"},
            description = "API 11, 7, 14, 13, 12: create, verify, read, update and delete an account")
    public void accountLifecycle() {
        User user = User.random();
        try {
            ApiResponse created = api.createAccount(user);
            assertEquals(created.responseCode(), 201);
            assertEquals(created.message(), "User created!");

            ApiResponse verified = api.verifyLogin(user.email(), user.password());
            assertEquals(verified.responseCode(), 200);
            assertEquals(verified.message(), "User exists!");

            ApiResponse detail = api.userDetailByEmail(user.email());
            assertEquals(detail.responseCode(), 200);
            assertEquals(detail.body().path("user").path("email").asText(), user.email());
            assertEquals(detail.body().path("user").path("name").asText(), user.name());

            User renamed = new User(user.name() + " Updated", user.email(), user.title(), user.birthDay(),
                    user.birthMonth(), user.birthYear(), user.country(), user.details());
            ApiResponse updated = api.updateAccount(renamed);
            assertEquals(updated.responseCode(), 200);
            assertEquals(updated.message(), "User updated!");
            assertEquals(api.userDetailByEmail(user.email()).body().path("user").path("name").asText(), renamed.name());

            ApiResponse deleted = api.deleteAccount(user.email(), user.password());
            assertEquals(deleted.responseCode(), 200);
            assertEquals(deleted.message(), "Account deleted!");
        } finally {
            api.deleteQuietly(user);
        }
    }

    @Test(groups = {"api", "regression"}, description = "API 8: verifyLogin without email is a bad request")
    public void verifyLoginWithoutEmail() {
        ApiResponse response = api.verifyLogin(null, "any-password");

        assertEquals(response.responseCode(), 400);
        assertEquals(response.message(), "Bad request, email or password parameter is missing in POST request.");
    }

    @Test(groups = {"api", "regression"}, description = "API 9: DELETE verifyLogin is not supported (405)")
    public void deleteToVerifyLoginIsRejected() {
        ApiResponse response = api.deleteVerifyLogin();

        assertEquals(response.responseCode(), 405);
        assertEquals(response.message(), "This request method is not supported.");
    }

    @Test(groups = {"api", "regression"}, description = "API 10: verifyLogin with unknown credentials returns 404")
    public void verifyLoginWithInvalidDetails() {
        ApiResponse response = api.verifyLogin("nobody." + System.nanoTime() + "@example.com", "wrong");

        assertEquals(response.responseCode(), 404);
        assertEquals(response.message(), "User not found!");
    }

    @Test(groups = {"api", "regression"}, description = "API 12: deleting an account that does not exist returns 404")
    public void deleteUnknownAccount() {
        ApiResponse response = api.deleteAccount("nobody." + System.nanoTime() + "@example.com", "wrong");

        assertEquals(response.responseCode(), 404);
        assertEquals(response.message(), "Account not found!");
    }
}

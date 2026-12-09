package com.automationexercise.framework.api;

import com.automationexercise.framework.config.ConfigReader;
import com.automationexercise.framework.model.AccountDetails;
import com.automationexercise.framework.model.User;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Client for the public practice API listed on /api_list. UI tests use it for fast account setup and
 * cleanup; API tests use it directly. All endpoints and parameters were checked against the live site.
 * Requests with a body are sent as application/x-www-form-urlencoded (DELETE fails without that header).
 */
public final class SiteApi {

    private static final Logger LOG = LogManager.getLogger(SiteApi.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Duration TIMEOUT = Duration.ofSeconds(30);
    private static final int OVERLOAD_ATTEMPTS = 3;
    private static final Duration OVERLOAD_PAUSE = Duration.ofSeconds(3);

    private final HttpClient http;
    private final String baseUrl;

    public SiteApi() {
        this(ConfigReader.get("base.url"));
    }

    public SiteApi(String siteUrl) {
        String trimmed = siteUrl.endsWith("/") ? siteUrl.substring(0, siteUrl.length() - 1) : siteUrl;
        this.baseUrl = trimmed + "/api";
        this.http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    }

    // ----- products and brands -----

    /** API 1. */
    public ApiResponse productsList() {
        return send("GET", "/productsList", null);
    }

    /** API 2: the site answers 405 on purpose. */
    public ApiResponse postProductsList() {
        return send("POST", "/productsList", Map.of());
    }

    /** API 3. */
    public ApiResponse brandsList() {
        return send("GET", "/brandsList", null);
    }

    /** API 4: the site answers 405 on purpose. */
    public ApiResponse putBrandsList() {
        return send("PUT", "/brandsList", Map.of());
    }

    /** API 5, or API 6 when {@code term} is null (missing parameter). */
    public ApiResponse searchProduct(String term) {
        return send("POST", "/searchProduct", term == null ? Map.of() : Map.of("search_product", term));
    }

    // ----- accounts -----

    /** API 7 / 10, or API 8 when {@code email} is null. */
    public ApiResponse verifyLogin(String email, String password) {
        Map<String, String> form = new LinkedHashMap<>();
        if (email != null) {
            form.put("email", email);
        }
        form.put("password", password);
        return send("POST", "/verifyLogin", form);
    }

    /** API 9: the site answers 405 on purpose. */
    public ApiResponse deleteVerifyLogin() {
        return send("DELETE", "/verifyLogin", Map.of());
    }

    /** API 11. Expected: responseCode 201 "User created!". */
    public ApiResponse createAccount(User user) {
        return send("POST", "/createAccount", accountForm(user));
    }

    /** API 12. Expected: responseCode 200 "Account deleted!", or 404 when it does not exist. */
    public ApiResponse deleteAccount(String email, String password) {
        return send("DELETE", "/deleteAccount", Map.of("email", email, "password", password));
    }

    /** API 13. */
    public ApiResponse updateAccount(User user) {
        return send("PUT", "/updateAccount", accountForm(user));
    }

    /** API 14. */
    public ApiResponse userDetailByEmail(String email) {
        return send("GET", "/getUserDetailByEmail?email=" + encode(email), null);
    }

    /** Creates the account and fails loudly if the site refuses, so tests never run without their user. */
    public User createUserOrFail(User user) {
        ApiResponse response = createAccount(user);
        if (response.responseCode() != 201) {
            throw new IllegalStateException("Could not create test user via API: " + response.responseCode()
                    + " " + response.message());
        }
        LOG.info("Created test user {} via API", user.email());
        return user;
    }

    /** Deletes the account if it still exists. Never throws: used for cleanup. */
    public void deleteQuietly(User user) {
        try {
            ApiResponse response = deleteAccount(user.email(), user.password());
            LOG.info("Cleanup of {}: {} {}", user.email(), response.responseCode(), response.message());
        } catch (RuntimeException e) {
            LOG.warn("Cleanup of {} failed: {}", user.email(), e.getMessage());
        }
    }

    private static Map<String, String> accountForm(User user) {
        AccountDetails d = user.details();
        Map<String, String> form = new LinkedHashMap<>();
        form.put("name", user.name());
        form.put("email", user.email());
        form.put("password", d.password());
        form.put("title", user.apiTitle());
        form.put("birth_date", String.valueOf(user.birthDay()));
        form.put("birth_month", user.birthMonthName());
        form.put("birth_year", String.valueOf(user.birthYear()));
        form.put("firstname", d.firstName());
        form.put("lastname", d.lastName());
        form.put("company", d.company());
        form.put("address1", d.address1());
        form.put("address2", d.address2());
        form.put("country", user.country());
        form.put("zipcode", d.zipcode());
        form.put("state", d.state());
        form.put("city", d.city());
        form.put("mobile_number", d.mobileNumber());
        return form;
    }

    /**
     * Sends the call; when the site answers with its HTML overload page instead of JSON (seen under heavy
     * load), waits and tries again, then gives up with {@link SiteOverloadedException}.
     */
    private ApiResponse send(String method, String path, Map<String, String> form) {
        String endpoint = method + " " + path.split("\\?")[0];
        for (int attempt = 1; ; attempt++) {
            HttpResponse<String> response = sendOnce(method, path, form);
            String body = response.body() == null ? "" : response.body().trim();
            if (!body.startsWith("<")) {
                return toApiResponse(response, body, method, path);
            }
            if (attempt == OVERLOAD_ATTEMPTS) {
                throw new SiteOverloadedException("The site answered " + endpoint + " with an HTML page instead of"
                        + " JSON " + OVERLOAD_ATTEMPTS + " times (site overloaded)");
            }
            LOG.warn("Site overloaded on {} (attempt {} of {}); waiting before trying again",
                    endpoint, attempt, OVERLOAD_ATTEMPTS);
            pause(OVERLOAD_PAUSE.multipliedBy(attempt));
        }
    }

    private ApiResponse toApiResponse(HttpResponse<String> response, String body, String method, String path) {
        try {
            JsonNode json = MAPPER.readTree(body);
            int code = json.path("responseCode").asInt(-1);
            String message = json.path("message").asText("");
            LOG.debug("{} {} -> http {} responseCode {}", method, path.split("\\?")[0], response.statusCode(), code);
            return new ApiResponse(response.statusCode(), code, message, json);
        } catch (IOException e) {
            throw new UncheckedIOException("API call returned unreadable JSON: " + method + " " + path.split("\\?")[0], e);
        }
    }

    private static void pause(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for the site", e);
        }
    }

    private HttpResponse<String> sendOnce(String method, String path, Map<String, String> form) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(TIMEOUT);
        if (form == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.header("Content-Type", "application/x-www-form-urlencoded")
                    .method(method, HttpRequest.BodyPublishers.ofString(toForm(form)));
        }
        try {
            return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new UncheckedIOException("API call failed: " + method + " " + path.split("\\?")[0], e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted during API call " + method + " " + path, e);
        }
    }

    private static String toForm(Map<String, String> form) {
        return form.entrySet().stream()
                .map(e -> encode(e.getKey()) + "=" + encode(e.getValue()))
                .collect(Collectors.joining("&"));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}

package com.automationexercise.framework.api;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * One answer from the site's API. The HTTP status is always 200; the real outcome is the
 * {@code responseCode} field in the JSON body (observed: 201 created, 200 ok, 400, 404, 405).
 */
public record ApiResponse(int httpStatus, int responseCode, String message, JsonNode body) {

    public boolean isOk() {
        return responseCode == 200 || responseCode == 201;
    }
}

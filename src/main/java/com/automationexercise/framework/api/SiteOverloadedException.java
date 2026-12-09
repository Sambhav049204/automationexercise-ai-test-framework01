package com.automationexercise.framework.api;

/**
 * The site answered an API call with its HTML "heavy load (queue full)" page instead of JSON.
 * This is an environment problem, not a product defect, so the retry analyzer retries it.
 */
public class SiteOverloadedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SiteOverloadedException(String message) {
        super(message);
    }
}

package com.automationexercise.framework.model;

import java.util.Objects;
import java.util.UUID;

/**
 * A complete site account: signup name and email, account information and address.
 * Every generated user has a unique email at example.com, and nothing here is real personal data.
 */
public record User(String name, String email, Title title, int birthDay, int birthMonth, int birthYear,
                   String country, AccountDetails details) {

    /** The radio buttons on the signup form ("Mr." and "Mrs."); the API takes "Mr" and "Mrs". */
    public enum Title { MR, MRS }

    private static final String[] MONTH_NAMES = {"January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"};

    public User {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(country, "country");
        Objects.requireNonNull(details, "details");
        if (birthMonth < 1 || birthMonth > 12) {
            throw new IllegalArgumentException("birthMonth must be 1 to 12: " + birthMonth);
        }
    }

    /** A fresh user with a unique email. "India" is the first country the signup form offers. */
    public static User random() {
        String id = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return new User("Test User " + id.substring(0, 6), "ae.test." + id + "@example.com",
                Title.MR, 10, 5, 1990, "India", AccountDetails.sample());
    }

    public String password() {
        return details.password();
    }

    public String birthMonthName() {
        return MONTH_NAMES[birthMonth - 1];
    }

    public String apiTitle() {
        return title == Title.MR ? "Mr" : "Mrs";
    }
}

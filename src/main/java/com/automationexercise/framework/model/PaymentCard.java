package com.automationexercise.framework.model;

/** Payment details for the practice site. Only dummy values are used; this is never a real card. */
public record PaymentCard(String nameOnCard, String number, String cvc, String expiryMonth, String expiryYear) {

    /** A well-known test number (it passes the Luhn check but belongs to no account). */
    public static PaymentCard dummy() {
        return new PaymentCard("Test User", "4111111111111111", "123", "12", "2035");
    }
}

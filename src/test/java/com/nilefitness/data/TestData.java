package com.nilefitness.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Test data used by many tests: a fake gym customer, products and test cards.
 * All card and wallet numbers are Paymob's public TEST credentials:
 * https://developers.paymob.com/paymob-docs/need-help/setup-guides/test-credentials
 */
public class TestData {

    // Paymob public test card (Mastercard)
    public static final String TEST_CARD_NUMBER = "5123456789012346";
    public static final String TEST_CARD_NAME = "Test Account";
    public static final String TEST_CARD_EXPIRY_MONTH = "01";
    public static final String TEST_CARD_EXPIRY_YEAR = "39";
    public static final String TEST_CARD_CVV = "123";

    // Paymob public test wallet
    public static final String TEST_WALLET_NUMBER = "01010101010";
    public static final String TEST_WALLET_PIN = "123456";
    public static final String TEST_WALLET_OTP = "123456";

    /** Maximum intention expiration in seconds (36 days), from the Create Intention docs. */
    public static final int MAX_EXPIRATION_SECONDS = 3110400;

    /** A gym member. The four mandatory fields are first_name, last_name, email and phone_number. */
    public static Map<String, Object> billingData() {
        Map<String, Object> billing = new HashMap<>();
        billing.put("first_name", "Omar");
        billing.put("last_name", "Hassan");
        billing.put("email", "omar.hassan." + shortId() + "@nilefitness.test");
        billing.put("phone_number", "+201000000000");
        billing.put("apartment", "NA");
        billing.put("floor", "NA");
        billing.put("street", "NA");
        billing.put("building", "NA");
        billing.put("city", "Cairo");
        billing.put("country", "EG");
        billing.put("state", "NA");
        return billing;
    }

    /** One item from the gym shop. Amount is in cents (piasters): 50000 = 500 EGP. */
    public static Map<String, Object> item(String name, int amountCents) {
        Map<String, Object> item = new HashMap<>();
        item.put("name", name);
        item.put("amount", amountCents);
        item.put("description", "Nile Fitness shop item");
        item.put("quantity", 1);
        return item;
    }

    /** A list with one item whose price equals the whole amount. */
    public static List<Map<String, Object>> oneItem(int amountCents) {
        List<Map<String, Object>> items = new ArrayList<>();
        items.add(item("Whey Protein 1kg", amountCents));
        return items;
    }

    /** A unique order reference, so two tests never use the same special_reference. */
    public static String uniqueReference() {
        return "NF-" + System.currentTimeMillis() + "-" + shortId();
    }

    private static String shortId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}

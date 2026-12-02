package com.nilefitness.utils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Calculates Paymob HMAC signatures so we can check that a callback really came from Paymob
 * and that nobody changed it on the way.
 *
 * Rules come from the public Paymob docs:
 * - Transaction callback: https://developers.paymob.com/paymob-docs/webhook-callbacks-and-hmac/hmac/hmac-transaction-callback
 * - Card token callback:  https://developers.paymob.com/paymob-docs/webhook-callbacks-and-hmac/hmac/hmac-for-card-tokens
 * - Subscription callback: https://developers.paymob.com/paymob-docs/subscription/hmac-calculation-for-subscription-callback
 *
 * The steps are always the same:
 * 1. Take some fields in a fixed order.
 * 2. Join their values into one string.
 * 3. Hash the string with HMAC-SHA512 using the HMAC secret from the dashboard.
 * 4. Compare the result with the "hmac" value Paymob sent.
 */
public class HmacUtil {

    /** The 20 fields of a transaction callback, in the order from the docs. */
    private static final String[] TRANSACTION_FIELDS = {
            "amount_cents", "created_at", "currency", "error_occured",
            "has_parent_transaction", "id", "integration_id", "is_3d_secure",
            "is_auth", "is_capture", "is_refunded", "is_standalone_payment",
            "is_voided", "order.id", "owner", "pending",
            "source_data.pan", "source_data.sub_type", "source_data.type", "success"
    };

    /** The 8 fields of a card token callback, in the order from the docs. */
    private static final String[] CARD_TOKEN_FIELDS = {
            "card_subtype", "created_at", "email", "id",
            "masked_pan", "merchant_id", "order_id", "token"
    };

    /**
     * Builds the string for a Transaction Processed Callback (the POST one).
     * @param obj the "obj" part of the callback JSON
     */
    public static String transactionString(Map<String, Object> obj) {
        StringBuilder text = new StringBuilder();
        for (String field : TRANSACTION_FIELDS) {
            text.append(readValue(obj, field));
        }
        return text.toString();
    }

    /**
     * Builds the string for a Transaction Response Callback (the GET redirect).
     * In the redirect all values are query parameters, so "order.id" is called "order_id"
     * and "source_data.pan" keeps the dot in its name.
     */
    public static String redirectString(Map<String, String> queryParams) {
        StringBuilder text = new StringBuilder();
        for (String field : TRANSACTION_FIELDS) {
            String name = field.equals("order.id") ? "order_id" : field;
            text.append(queryParams.get(name));
        }
        return text.toString();
    }

    /** Builds the string for a card token callback. */
    public static String cardTokenString(Map<String, Object> obj) {
        StringBuilder text = new StringBuilder();
        for (String field : CARD_TOKEN_FIELDS) {
            text.append(readValue(obj, field));
        }
        return text.toString();
    }

    /** Builds the string for a subscription callback: "{trigger_type}for{subscription id}". */
    public static String subscriptionString(String triggerType, Object subscriptionId) {
        return triggerType + "for" + subscriptionId;
    }

    /** Hashes the text with HMAC-SHA512 and returns it as lowercase hex. */
    public static String sign(String text, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            byte[] hash = mac.doFinal(text.getBytes(StandardCharsets.UTF_8));

            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new RuntimeException("Could not calculate HMAC", e);
        }
    }

    /** True if the HMAC we calculate is the same as the one Paymob sent. */
    public static boolean isValidTransaction(Map<String, Object> obj, String receivedHmac, String secret) {
        String calculated = sign(transactionString(obj), secret);
        return calculated.equalsIgnoreCase(receivedHmac);
    }

    /**
     * Reads a value from the JSON map. A name with a dot like "order.id"
     * means: open "order", then read "id".
     */
    @SuppressWarnings("unchecked")
    private static String readValue(Map<String, Object> obj, String field) {
        Object value = obj;
        for (String part : field.split("\\.")) {
            if (!(value instanceof Map)) {
                return "null";
            }
            value = ((Map<String, Object>) value).get(part);
        }
        return String.valueOf(value);
    }
}

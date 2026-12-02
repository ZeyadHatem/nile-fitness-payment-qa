package com.nilefitness.api;

import io.restassured.response.Response;

import java.util.HashMap;
import java.util.Map;

/**
 * Refund, Void and Capture. All three use the secret key.
 * Docs: https://developers.paymob.com/paymob-docs/manage-payment-apis/refund
 *       https://developers.paymob.com/paymob-docs/manage-payment-apis/void
 *       https://developers.paymob.com/paymob-docs/manage-payment-apis/capture
 */
public class ManagePaymentsApi extends BaseApi {

    /** Gives money back to the customer. Can be partial. */
    public static Response refund(Object transactionId, int amountCents) {
        Map<String, Object> body = new HashMap<>();
        body.put("transaction_id", transactionId);
        body.put("amount_cents", amountCents);
        return withSecretKey()
                .body(body)
                .post("/api/acceptance/void_refund/refund");
    }

    /** Cancels a transaction on the same day, before it is settled. Always the full amount. */
    public static Response voidTransaction(Object transactionId) {
        Map<String, Object> body = new HashMap<>();
        body.put("transaction_id", transactionId);
        return withSecretKey()
                .body(body)
                .post("/api/acceptance/void_refund/void");
    }

    /** Takes money that was only held (authorized) before. Can be partial. */
    public static Response capture(Object transactionId, int amountCents) {
        Map<String, Object> body = new HashMap<>();
        body.put("transaction_id", String.valueOf(transactionId));
        body.put("amount_cents", String.valueOf(amountCents));
        return withSecretKey()
                .body(body)
                .post("/api/acceptance/capture");
    }
}

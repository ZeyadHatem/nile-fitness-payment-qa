package com.nilefitness.api;

import io.restassured.response.Response;

import java.util.HashMap;
import java.util.Map;

/**
 * Transaction Inquiry: asks Paymob "what is the real status of this transaction?".
 * We use it as a second source of truth next to the callback.
 * Docs: https://developers.paymob.com/paymob-docs/transaction-inquiry-apis/transaction-inquiry/by-transaction-id
 *       https://developers.paymob.com/paymob-docs/transaction-inquiry-apis/transaction-inquiry/by-order-id-or-reference
 *       https://developers.paymob.com/paymob-docs/transaction-inquiry-apis/card-token-inquiry
 */
public class InquiryApi extends BaseApi {

    public static Response byTransactionId(Object transactionId) {
        return withAuthToken()
                .get("/api/acceptance/transactions/" + transactionId);
    }

    public static Response byOrderId(Object orderId) {
        Map<String, Object> body = new HashMap<>();
        body.put("auth_token", AuthApi.getToken());
        body.put("order_id", String.valueOf(orderId));
        return noAuth()
                .body(body)
                .post("/api/ecommerce/orders/transaction_inquiry");
    }

    /**
     * Same as byOrderId, but asks again every 3 seconds (up to maxSeconds) while Paymob answers
     * 404 "Order Not Found". Observed: for a just-paid order this can happen for a short time.
     */
    public static Response byOrderIdWhenAvailable(Object orderId, int maxSeconds) {
        Response response = byOrderId(orderId);
        for (int waited = 0; waited < maxSeconds && response.statusCode() == 404; waited += 3) {
            try {
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            response = byOrderId(orderId);
        }
        return response;
    }

    public static Response byMerchantOrderId(String merchantOrderId) {
        Map<String, Object> body = new HashMap<>();
        body.put("auth_token", AuthApi.getToken());
        body.put("merchant_order_id", merchantOrderId);
        return noAuth()
                .body(body)
                .post("/api/ecommerce/orders/transaction_inquiry");
    }

    /** Returns the card token saved during the payment of this order (if "save card" was ticked). */
    public static Response cardTokensByOrderId(Object orderId) {
        Map<String, Object> body = new HashMap<>();
        body.put("auth_token", AuthApi.getToken());
        body.put("order_id", orderId);
        return noAuth()
                .body(body)
                .post("/api/acceptance/order_card_tokens");
    }
}

package com.nilefitness.api;

import com.nilefitness.data.TestData;
import io.restassured.response.Response;

import java.util.HashMap;
import java.util.Map;

/**
 * The Pay request. It takes a payment key (from the intention) and a payment source.
 * Docs: https://developers.paymob.com/paymob-docs/pay-with-saved-cards/mit
 */
public class PaymentApi extends BaseApi {

    /** Pays with a saved card token (MOTO / merchant initiated). No customer page, no OTP. */
    public static Response payWithSavedCard(String cardToken, String paymentKey) {
        Map<String, Object> source = new HashMap<>();
        source.put("identifier", cardToken);
        source.put("subtype", "TOKEN");
        return pay(source, paymentKey);
    }

    /** Pays with a mobile wallet number. The customer then approves it with an OTP. */
    public static Response payWithWallet(String walletNumber, String paymentKey) {
        Map<String, Object> source = new HashMap<>();
        source.put("identifier", walletNumber);
        source.put("subtype", "WALLET");
        return pay(source, paymentKey);
    }

    /** Asks for a kiosk reference number. The customer pays cash later with this number. */
    public static Response payWithKiosk(String paymentKey) {
        Map<String, Object> source = new HashMap<>();
        source.put("identifier", "AGGREGATOR");
        source.put("subtype", "AGGREGATOR");
        return pay(source, paymentKey);
    }

    /** Pays with the public test card. Paymob answers with a 3DS page to open in the browser. */
    public static Response payWithTestCard(String paymentKey) {
        Map<String, Object> source = new HashMap<>();
        source.put("identifier", TestData.TEST_CARD_NUMBER);
        source.put("sourceholder_name", TestData.TEST_CARD_NAME);
        source.put("subtype", "CARD");
        source.put("expiry_month", TestData.TEST_CARD_EXPIRY_MONTH);
        source.put("expiry_year", TestData.TEST_CARD_EXPIRY_YEAR);
        source.put("cvn", TestData.TEST_CARD_CVV);
        return pay(source, paymentKey);
    }

    /**
     * The page the customer must open next (3DS page for cards, OTP page for wallets).
     * Paymob puts it in one of these fields depending on the payment method.
     */
    public static String redirectUrlOf(Response payment) {
        String[] places = {"redirect_url", "data.redirect_url", "redirection_url", "iframe_redirection_url"};
        for (String place : places) {
            String url = payment.jsonPath().getString(place);
            if (url != null && url.startsWith("http")) {
                return url;
            }
        }
        return null;
    }

    /**
     * The Pay response is "flat": the order ID is in "order".
     * Callbacks and the Inquiry API nest it as "order.id". This works for both.
     */
    public static Object orderIdOf(Response response) {
        Object nested = response.jsonPath().get("order.id");
        return nested != null ? nested : response.jsonPath().get("order");
    }

    private static Response pay(Map<String, Object> source, String paymentKey) {
        Map<String, Object> body = new HashMap<>();
        body.put("source", source);
        body.put("payment_token", paymentKey);
        return noAuth()
                .body(body)
                .post("/api/acceptance/payments/pay");
    }
}

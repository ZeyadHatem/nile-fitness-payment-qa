package com.nilefitness.flows;

import com.nilefitness.api.IntentionApi;
import com.nilefitness.api.PaymentApi;
import com.nilefitness.config.Config;
import io.restassured.response.Response;
import org.testng.SkipException;

import java.util.Map;

/**
 * Small "recipes" that many tests need, for example "give me a new paid transaction of 500 EGP".
 * Keeping them here means each test only contains the part it is really testing.
 */
public class PaymentFlows {

    /**
     * Makes a real paid transaction in seconds, with no browser:
     * 1. Create an intention with the MOTO integration.
     * 2. Pay it with the saved card token.
     * Used by the refund and void tests, which each need a fresh paid transaction.
     *
     * @param notificationUrl where Paymob should send the callback, or null to use the dashboard setting
     * @return the Pay response (it has id, success, amount_cents, order.id ...)
     */
    public static Response newMotoPayment(int amountCents, String notificationUrl) {
        String cardToken = requireSavedCardToken();

        Map<String, Object> body = IntentionApi.validBody(amountCents, Config.motoIntegrationId());
        if (notificationUrl != null) {
            body.put("notification_url", notificationUrl);
        }
        Response intention = IntentionApi.create(body);
        if (intention.statusCode() != 201) {
            throw new IllegalStateException("MOTO intention failed: " + intention.asString());
        }

        String paymentKey = IntentionApi.paymentKeyFor(intention, Config.motoIntegrationId());
        Response payment = PaymentApi.payWithSavedCard(cardToken, paymentKey);
        if (!payment.jsonPath().getBoolean("success")) {
            throw new IllegalStateException("MOTO payment was not successful: " + payment.asString());
        }
        return payment;
    }

    public static Response newMotoPayment(int amountCents) {
        return newMotoPayment(amountCents, null);
    }

    /** Stops the test as SKIPPED (not failed) when we do not have a saved card yet. */
    public static String requireSavedCardToken() {
        String token = Config.savedCardToken();
        if (token == null) {
            throw new SkipException("No saved card token: SAVED_CARD_TOKEN is not set and SavedCardSetup could not save a card.");
        }
        return token;
    }
}

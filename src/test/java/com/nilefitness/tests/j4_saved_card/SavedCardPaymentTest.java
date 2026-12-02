package com.nilefitness.tests.j4_saved_card;

import com.nilefitness.api.IntentionApi;
import com.nilefitness.api.InquiryApi;
import com.nilefitness.api.PaymentApi;
import com.nilefitness.config.Config;
import com.nilefitness.flows.PaymentFlows;
import com.nilefitness.utils.Checks;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * J4: A returning member buys again with one click, using the card saved last time.
 * Paymob product: Saved Card Token + MOTO integration.
 *
 * Saving the card (TC-J4-01) needs the browser, so it is in the UI tests.
 */
public class SavedCardPaymentTest {

    private static final int AMOUNT = 30000; // 300 EGP

    @Test(description = "TC-J4-02 | Verify MOTO payment with a saved token succeeds without any page")
    public void motoPaymentWithSavedTokenSucceeds() {
        Response payment = PaymentFlows.newMotoPayment(AMOUNT);

        Assert.assertTrue(payment.jsonPath().getBoolean("success"));
        Assert.assertFalse(payment.jsonPath().getBoolean("pending"), "MOTO needs no OTP, so it is never pending");
        Assert.assertEquals(payment.jsonPath().getInt("amount_cents"), AMOUNT);
    }

    @Test(description = "TC-J4-03 | Verify the inquiry after a MOTO payment matches the pay response")
    public void inquiryAfterMotoMatchesPayResponse() {
        Response payment = PaymentFlows.newMotoPayment(AMOUNT);

        Response inquiry = InquiryApi.byTransactionId(payment.jsonPath().get("id"));

        Assert.assertEquals(inquiry.statusCode(), 200);
        Assert.assertEquals(inquiry.jsonPath().getString("id"), payment.jsonPath().getString("id"));
        Assert.assertEquals(inquiry.jsonPath().getInt("amount_cents"), AMOUNT);
        Assert.assertTrue(inquiry.jsonPath().getBoolean("success"));
    }

    @Test(description = "TC-J4-04 | Verify payment with a random token fails")
    public void randomTokenFails() {
        String paymentKey = newMotoPaymentKey();

        Response payment = PaymentApi.payWithSavedCard("this-token-does-not-exist-123", paymentKey);

        Checks.assertMoneyActionRefused(payment, "A random token must not charge anyone");
    }

    @Test(description = "TC-J4-05 | Verify payment with a token that has one character changed fails")
    public void tokenWithOneCharacterChangedFails() {
        String realToken = PaymentFlows.requireSavedCardToken();
        char last = realToken.charAt(realToken.length() - 1);
        char different = (last == 'a') ? 'b' : 'a';
        String changedToken = realToken.substring(0, realToken.length() - 1) + different;

        Response payment = PaymentApi.payWithSavedCard(changedToken, newMotoPaymentKey());

        Checks.assertMoneyActionRefused(payment, "A token with one wrong character must not work");
    }

    @Test(description = "TC-J4-06 | Verify a used payment key cannot charge the customer a second time")
    public void usedPaymentKeyCannotChargeAgain() {
        String token = PaymentFlows.requireSavedCardToken();
        String paymentKey = newMotoPaymentKey();

        Response first = PaymentApi.payWithSavedCard(token, paymentKey);
        Assert.assertTrue(first.jsonPath().getBoolean("success"), "First payment should work");

        Response second = PaymentApi.payWithSavedCard(token, paymentKey);

        Checks.assertMoneyActionRefused(second, "The same payment key must not charge twice");
    }

    private String newMotoPaymentKey() {
        Response intention = IntentionApi.createValid(AMOUNT, Config.motoIntegrationId());
        return IntentionApi.paymentKeyFor(intention, Config.motoIntegrationId());
    }
}

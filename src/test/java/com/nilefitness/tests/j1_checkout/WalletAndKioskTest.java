package com.nilefitness.tests.j1_checkout;

import com.nilefitness.api.IntentionApi;
import com.nilefitness.api.InquiryApi;
import com.nilefitness.api.PaymentApi;
import com.nilefitness.config.Config;
import com.nilefitness.data.TestData;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * J1: the other two ways a member can pay for the supplement: mobile wallet and kiosk (cash).
 */
public class WalletAndKioskTest {

    private static final int AMOUNT = 25000; // 250 EGP

    @Test(description = "TC-J1-03a | Verify a wallet payment starts and waits for the customer OTP")
    public void walletPaymentWaitsForOtp() {
        Response intention = IntentionApi.createValid(AMOUNT, Config.walletIntegrationId());
        String paymentKey = IntentionApi.paymentKeyFor(intention, Config.walletIntegrationId());

        Response payment = PaymentApi.payWithWallet(TestData.TEST_WALLET_NUMBER, paymentKey);

        Assert.assertEquals(payment.statusCode(), 200);
        Assert.assertTrue(payment.jsonPath().getBoolean("pending"),
                "The wallet payment waits until the customer enters the OTP");
        Assert.assertNotNull(PaymentApi.redirectUrlOf(payment),
                "The customer must get a page to enter the wallet PIN and OTP");
    }

    @Test(description = "TC-J1-04 | Verify a kiosk payment returns a reference number and stays pending")
    public void kioskPaymentReturnsReference() {
        Response intention = IntentionApi.createValid(AMOUNT, Config.kioskIntegrationId());
        String paymentKey = IntentionApi.paymentKeyFor(intention, Config.kioskIntegrationId());

        Response payment = PaymentApi.payWithKiosk(paymentKey);

        Assert.assertEquals(payment.statusCode(), 200);
        Assert.assertTrue(payment.jsonPath().getBoolean("pending"), "Kiosk stays pending until cash is paid");
        Assert.assertFalse(payment.jsonPath().getBoolean("success"));
        Assert.assertNotNull(payment.jsonPath().getString("data.bill_reference"),
                "The member needs a reference number to pay at the kiosk");

        // The inquiry must show the same pending state
        Response inquiry = InquiryApi.byTransactionId(payment.jsonPath().get("id"));
        Assert.assertTrue(inquiry.jsonPath().getBoolean("pending"));
    }
}

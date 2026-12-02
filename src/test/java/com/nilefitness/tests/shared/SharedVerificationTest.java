package com.nilefitness.tests.shared;

import com.nilefitness.api.InquiryApi;
import com.nilefitness.api.PaymentApi;
import com.nilefitness.api.WebhookSiteApi;
import com.nilefitness.config.Config;
import com.nilefitness.flows.PaymentFlows;
import com.nilefitness.utils.HmacUtil;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.Map;

/**
 * Shared Verification Layer (roadmap phase 3).
 * Answers two questions after any payment:
 * 1. Did this callback really come from Paymob, unchanged? (HMAC)
 * 2. Does the callback say the same thing as the Inquiry API? (second source of truth)
 *
 * One MOTO payment of 500 EGP is made at the start and all tests in this class check it.
 */
public class SharedVerificationTest {

    private static final int AMOUNT = 50000;

    private Response payment;
    private Map<String, Object> callbackObj;
    private String callbackHmac;

    @BeforeClass
    public void makeOnePaymentAndCatchItsCallback() {
        String inbox = WebhookSiteApi.createInbox();
        payment = PaymentFlows.newMotoPayment(AMOUNT, WebhookSiteApi.inboxUrl(inbox));

        Map<String, String> callback = WebhookSiteApi.waitForTransactionCallback(
                inbox, payment.jsonPath().get("id"), 60);
        if (callback != null) {
            callbackObj = new JsonPath(callback.get("body")).getMap("obj");
            callbackHmac = callback.get("hmac");
        }
    }

    @Test(description = "TC-SH-01 | Verify HMAC of a genuine successful transaction callback")
    public void genuineCallbackHmacMatches() {
        requireCallback();
        Assert.assertTrue(HmacUtil.isValidTransaction(callbackObj, callbackHmac, Config.hmacSecret()),
                "The HMAC we calculate must equal the HMAC Paymob sent");
        Assert.assertEquals(callbackObj.get("success"), true);
    }

    @Test(description = "TC-SH-05 | Verify inquiry by transaction ID matches the payment")
    public void inquiryByTransactionIdMatches() {
        Object transactionId = payment.jsonPath().get("id");

        Response inquiry = InquiryApi.byTransactionId(transactionId);

        Assert.assertEquals(inquiry.statusCode(), 200);
        Assert.assertEquals(inquiry.jsonPath().getString("id"), String.valueOf(transactionId));
        Assert.assertEquals(inquiry.jsonPath().getInt("amount_cents"), AMOUNT);
        Assert.assertTrue(inquiry.jsonPath().getBoolean("success"));
        Assert.assertEquals(inquiry.jsonPath().getString("currency"), "EGP");
    }

    @Test(description = "TC-SH-05b | Verify inquiry agrees with the callback on id, amount and success")
    public void inquiryMatchesCallback() {
        requireCallback();
        Response inquiry = InquiryApi.byTransactionId(callbackObj.get("id"));

        Assert.assertEquals(inquiry.jsonPath().getString("id"), String.valueOf(callbackObj.get("id")));
        Assert.assertEquals(inquiry.jsonPath().getString("amount_cents"), String.valueOf(callbackObj.get("amount_cents")));
        Assert.assertEquals(inquiry.jsonPath().getString("success"), String.valueOf(callbackObj.get("success")));
    }

    @Test(description = "TC-SH-06 | Verify inquiry by order ID returns the same transaction")
    public void inquiryByOrderIdReturnsSameTransaction() {
        Object orderId = PaymentApi.orderIdOf(payment);

        Response inquiry = InquiryApi.byOrderIdWhenAvailable(orderId, 30);

        Assert.assertEquals(inquiry.statusCode(), 200);
        Assert.assertEquals(inquiry.jsonPath().getString("id"), payment.jsonPath().getString("id"));
        Assert.assertEquals(inquiry.jsonPath().getInt("amount_cents"), AMOUNT);
    }

    private void requireCallback() {
        if (callbackObj == null) {
            throw new SkipException("No callback arrived on webhook.site within 60 seconds");
        }
    }
}

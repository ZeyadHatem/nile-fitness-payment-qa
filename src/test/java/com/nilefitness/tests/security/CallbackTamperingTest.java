package com.nilefitness.tests.security;

import com.nilefitness.api.InquiryApi;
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

import java.util.HashMap;
import java.util.Map;

/**
 * Security: can someone fake a payment result?
 *
 * Idea: take a REAL callback from Paymob, change one value (like an attacker would),
 * keep Paymob's original HMAC, and check that our HMAC verification catches the change.
 * If it did not, the gym would give a service to someone who never paid.
 */
public class CallbackTamperingTest {

    private Map<String, Object> genuine;
    private String genuineHmac;
    private String otherTransactionHmac;

    @BeforeClass
    public void catchTwoRealCallbacks() {
        String inbox = WebhookSiteApi.createInbox();
        Response first = PaymentFlows.newMotoPayment(50000, WebhookSiteApi.inboxUrl(inbox));
        Response second = PaymentFlows.newMotoPayment(10000, WebhookSiteApi.inboxUrl(inbox));

        Map<String, String> firstCallback = WebhookSiteApi.waitForTransactionCallback(inbox, first.jsonPath().get("id"), 60);
        Map<String, String> secondCallback = WebhookSiteApi.waitForTransactionCallback(inbox, second.jsonPath().get("id"), 60);
        if (firstCallback == null || secondCallback == null) {
            throw new SkipException("Callbacks did not arrive on webhook.site in time");
        }
        genuine = new JsonPath(firstCallback.get("body")).getMap("obj");
        genuineHmac = firstCallback.get("hmac");
        otherTransactionHmac = secondCallback.get("hmac");
    }

    @Test(description = "TC-SEC-00 | Control: the untouched callback passes HMAC verification")
    public void untouchedCallbackPasses() {
        Assert.assertTrue(HmacUtil.isValidTransaction(genuine, genuineHmac, Config.hmacSecret()));
    }

    @Test(description = "TC-SEC-01 | Verify a callback with a changed amount is detected")
    public void changedAmountIsDetected() {
        Map<String, Object> fake = copy(genuine);
        fake.put("amount_cents", 100); // attacker pays 1 EGP instead of 500

        Assert.assertFalse(HmacUtil.isValidTransaction(fake, genuineHmac, Config.hmacSecret()));
    }

    @Test(description = "TC-SEC-02 | Verify a callback whose success flag was flipped is detected")
    public void flippedSuccessIsDetected() {
        Map<String, Object> fake = copy(genuine);
        fake.put("success", !(Boolean) genuine.get("success"));

        Assert.assertFalse(HmacUtil.isValidTransaction(fake, genuineHmac, Config.hmacSecret()));
    }

    @Test(description = "TC-SEC-03 | Verify a callback with a changed refund flag is detected")
    public void changedRefundFlagIsDetected() {
        Map<String, Object> fake = copy(genuine);
        fake.put("is_refunded", !(Boolean) genuine.get("is_refunded"));

        Assert.assertFalse(HmacUtil.isValidTransaction(fake, genuineHmac, Config.hmacSecret()));
    }

    @Test(description = "TC-SEC-05 | Verify an HMAC copied from another transaction is rejected")
    public void hmacFromAnotherTransactionIsRejected() {
        Assert.assertFalse(HmacUtil.isValidTransaction(genuine, otherTransactionHmac, Config.hmacSecret()));
    }

    @Test(description = "TC-SEC-06 | Verify a wrong HMAC secret fails verification")
    public void wrongSecretFails() {
        Assert.assertFalse(HmacUtil.isValidTransaction(genuine, genuineHmac, "not-the-real-secret"));
    }

    @Test(description = "TC-SEC-07 | Verify the card number is masked in the callback and the inquiry")
    @SuppressWarnings("unchecked")
    public void cardNumberIsMasked() {
        String callbackPan = String.valueOf(((Map<String, Object>) genuine.get("source_data")).get("pan"));
        String inquiryPan = InquiryApi.byTransactionId(genuine.get("id")).jsonPath().getString("source_data.pan");

        // A full card number is 13 to 19 digits. We must only ever see the last 4.
        Assert.assertFalse(callbackPan.matches("\\d{13,19}"), "Callback shows the full card number");
        Assert.assertFalse(inquiryPan.matches("\\d{13,19}"), "Inquiry shows the full card number");
    }

    private Map<String, Object> copy(Map<String, Object> original) {
        return new HashMap<>(original);
    }
}

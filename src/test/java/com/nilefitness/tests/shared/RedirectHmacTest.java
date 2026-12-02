package com.nilefitness.tests.shared;

import com.nilefitness.api.IntentionApi;
import com.nilefitness.api.PaymentApi;
import com.nilefitness.config.Config;
import com.nilefitness.utils.HmacUtil;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

/**
 * TC-SH-02: the flat (redirect style) HMAC.
 *
 * When a card payment needs 3DS, the Pay response comes back "pending", in the same flat
 * key/value shape as the Transaction Response Callback (the browser redirect), and it carries
 * its own "hmac". So we can check the redirect HMAC rule without opening a browser.
 */
public class RedirectHmacTest {

    @Test(description = "TC-SH-02 | Verify HMAC of the flat (redirect style) transaction data")
    public void flatTransactionDataHmacMatches() {
        Response intention = IntentionApi.createValid(15000, Config.cardIntegrationId());
        String paymentKey = IntentionApi.paymentKeyFor(intention, Config.cardIntegrationId());

        Response payment = PaymentApi.payWithTestCard(paymentKey);
        Assert.assertEquals(payment.statusCode(), 200);

        // In the flat shape the order id is in "order"; the redirect rule calls it "order_id"
        Map<String, String> params = new HashMap<>();
        Map<String, Object> raw = payment.jsonPath().getMap("");
        for (Map.Entry<String, Object> entry : raw.entrySet()) {
            params.put(entry.getKey(), String.valueOf(entry.getValue()));
        }
        params.put("order_id", params.get("order"));

        String calculated = HmacUtil.sign(HmacUtil.redirectString(params), Config.hmacSecret());

        Assert.assertEquals(calculated, params.get("hmac"), "Our HMAC must equal the one Paymob sent");
    }
}

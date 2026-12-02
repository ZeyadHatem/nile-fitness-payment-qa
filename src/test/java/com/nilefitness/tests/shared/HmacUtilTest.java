package com.nilefitness.tests.shared;

import com.nilefitness.utils.HmacUtil;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

/**
 * Checks our HMAC code itself, before we trust it in the other tests.
 * These tests need no keys and no internet, because they use the public sample
 * from the Paymob HMAC docs page.
 */
public class HmacUtilTest {

    @Test(description = "TC-SH-00a | HMAC string is built in the documented field order")
    public void transactionStringMatchesDocsSample() {
        Map<String, Object> sourceData = new HashMap<>();
        sourceData.put("pan", "2346");
        sourceData.put("sub_type", "MasterCard");
        sourceData.put("type", "card");

        Map<String, Object> order = new HashMap<>();
        order.put("id", 217503754);

        Map<String, Object> obj = new HashMap<>();
        obj.put("amount_cents", 100000);
        obj.put("created_at", "2024-06-13T11:33:44.592345");
        obj.put("currency", "EGP");
        obj.put("error_occured", false);
        obj.put("has_parent_transaction", false);
        obj.put("id", 192036465);
        obj.put("integration_id", 4097558);
        obj.put("is_3d_secure", true);
        obj.put("is_auth", false);
        obj.put("is_capture", false);
        obj.put("is_refunded", false);
        obj.put("is_standalone_payment", true);
        obj.put("is_voided", false);
        obj.put("order", order);
        obj.put("owner", 302852);
        obj.put("pending", false);
        obj.put("source_data", sourceData);
        obj.put("success", true);

        // The exact string shown on the Paymob docs page
        String expected = "1000002024-06-13T11:33:44.592345EGPfalsefalse1920364654097558"
                + "truefalsefalsefalsetruefalse217503754302852false2346MasterCardcardtrue";

        Assert.assertEquals(HmacUtil.transactionString(obj), expected);
    }

    @Test(description = "TC-SH-00b | Subscription HMAC string is trigger_type + 'for' + id")
    public void subscriptionStringMatchesDocs() {
        Assert.assertEquals(HmacUtil.subscriptionString("suspended", 1264), "suspendedfor1264");
    }

    @Test(description = "TC-SH-00c | Same text and secret always give the same HMAC, a different secret does not")
    public void signIsStableAndDependsOnSecret() {
        String first = HmacUtil.sign("hello", "secret-1");
        String second = HmacUtil.sign("hello", "secret-1");
        String other = HmacUtil.sign("hello", "secret-2");

        Assert.assertEquals(first, second);
        Assert.assertNotEquals(first, other);
        Assert.assertEquals(first.length(), 128, "SHA-512 in hex is 128 characters");
    }
}

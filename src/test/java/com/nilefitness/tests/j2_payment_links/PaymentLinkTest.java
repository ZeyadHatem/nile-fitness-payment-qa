package com.nilefitness.tests.j2_payment_links;

import com.nilefitness.api.PaymentLinkApi;
import com.nilefitness.data.TestData;
import com.nilefitness.utils.Checks;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * J2: A personal trainer sends a member an invoice link on WhatsApp.
 * Paymob product: Payment Links (QuickLinks API).
 */
public class PaymentLinkTest {

    private static final int AMOUNT = 120000; // 1200 EGP for 8 sessions
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    @Test(description = "TC-J2-01 | Verify a valid payment link is created")
    public void validLinkIsCreated() {
        Map<String, String> form = PaymentLinkApi.validForm(AMOUNT);

        Response response = PaymentLinkApi.create(form);

        Checks.assertSuccessStatus(response, 200, 201);
        Assert.assertNotNull(response.jsonPath().get("id"));
        Assert.assertTrue(response.jsonPath().getString("client_url").startsWith("https://"),
                "The member needs a link to open");
        Assert.assertEquals(response.jsonPath().getInt("amount_cents"), AMOUNT);
        Assert.assertEquals(response.jsonPath().getString("reference_id"), form.get("reference_id"));
        Assert.assertEquals(response.jsonPath().getString("state"), "created");
    }

    @Test(description = "TC-J2-03 | Verify expires_at in the past is rejected")
    public void expiryInThePastIsRejected() {
        Map<String, String> form = PaymentLinkApi.validForm(AMOUNT);
        form.put("expires_at", LocalDateTime.now().minusDays(1).format(DATE_FORMAT));

        Response response = PaymentLinkApi.create(form);

        Checks.assertRejected(response, "A link cannot expire before it is created");
        Assert.assertTrue(response.asString().contains("expires_at"), "The error should name the field");
    }

    @Test(description = "TC-J2-04 | Verify a duplicate reference_id is rejected")
    public void duplicateReferenceIsRejected() {
        String reference = TestData.uniqueReference();
        Map<String, String> first = PaymentLinkApi.validForm(AMOUNT);
        first.put("reference_id", reference);
        Checks.assertSuccessStatus(PaymentLinkApi.create(first), 200, 201);

        Map<String, String> second = PaymentLinkApi.validForm(AMOUNT);
        second.put("reference_id", reference);
        Response response = PaymentLinkApi.create(second);

        Checks.assertRejected(response, "reference_id must be unique");
    }

    @Test(description = "TC-J2-05 | Verify is_live=true with a test integration is rejected")
    public void liveFlagWithTestIntegrationIsRejected() {
        Map<String, String> form = PaymentLinkApi.validForm(AMOUNT);
        form.put("is_live", "true");

        Response response = PaymentLinkApi.create(form);

        Assert.assertEquals(response.statusCode(), 404, "Docs: integration status must match is_live");
    }

    @Test(description = "TC-J2-07 | Verify allowed_countries 'EG,SA' is returned as a list")
    public void allowedCountriesReturnedAsList() {
        Map<String, String> form = PaymentLinkApi.validForm(AMOUNT);
        form.put("collect_shipping_details", "true");
        form.put("allowed_countries", "EG,SA");

        Response response = PaymentLinkApi.create(form);

        Checks.assertSuccessStatus(response, 200, 201);
        List<String> countries = response.jsonPath().getList("allowed_countries");
        Assert.assertEquals(countries, List.of("EG", "SA"));
    }

    @Test(description = "TC-J2-08 | Verify a link can be cancelled")
    public void linkCanBeCancelled() {
        Object linkId = PaymentLinkApi.create(PaymentLinkApi.validForm(AMOUNT)).jsonPath().get("id");

        Response response = PaymentLinkApi.cancel(linkId);

        Assert.assertEquals(response.statusCode(), 200);
        Assert.assertTrue(response.jsonPath().getBoolean("success"));
    }

    @Test(description = "TC-J2-09 | Verify cancelling an already cancelled link is rejected")
    public void cancellingTwiceIsRejected() {
        Object linkId = PaymentLinkApi.create(PaymentLinkApi.validForm(AMOUNT)).jsonPath().get("id");
        PaymentLinkApi.cancel(linkId);

        Response response = PaymentLinkApi.cancel(linkId);

        Checks.assertMoneyActionRefused(response, "A cancelled link cannot be cancelled again");
    }

    @Test(description = "TC-J2-12 | Verify a negative amount_cents is rejected")
    public void negativeAmountIsRejected() {
        Response response = PaymentLinkApi.create(PaymentLinkApi.validForm(-100));

        Checks.assertRejected(response, "A link cannot ask for a negative amount");
    }
}

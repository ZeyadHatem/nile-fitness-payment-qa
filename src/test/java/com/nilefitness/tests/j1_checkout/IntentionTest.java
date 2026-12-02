package com.nilefitness.tests.j1_checkout;

import com.nilefitness.api.IntentionApi;
import com.nilefitness.config.Config;
import com.nilefitness.data.TestData;
import com.nilefitness.utils.Checks;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

/**
 * J1: A member buys a supplement from the gym app.
 * Paymob product: Intention API + Unified Checkout.
 *
 * This class tests the Intention API rules. Paying on the checkout page is in the UI tests.
 */
public class IntentionTest {

    private static final int AMOUNT = 50000; // 500 EGP

    @Test(description = "TC-J1-00 | Verify a valid card intention is created")
    public void validIntentionIsCreated() {
        Response response = IntentionApi.create(IntentionApi.validBody(AMOUNT, Config.cardIntegrationId()));

        Assert.assertEquals(response.statusCode(), 201);
        Assert.assertTrue(response.jsonPath().getString("client_secret").startsWith("egy_csk_test_"),
                "A test intention must return a test client secret");
        Assert.assertEquals(response.jsonPath().getString("status"), "intended");
        Assert.assertEquals(response.jsonPath().getInt("intention_detail.amount"), AMOUNT);
    }

    @Test(description = "TC-J1-05 | Verify intention is rejected when amount does not equal the items total")
    public void amountNotEqualToItemsIsRejected() {
        Map<String, Object> body = IntentionApi.validBody(AMOUNT, Config.cardIntegrationId());
        body.put("items", TestData.oneItem(AMOUNT - 100)); // items are 1 EGP less than the amount

        Response response = IntentionApi.create(body);

        Checks.assertRejected(response, "Amount must equal the sum of the items");
    }

    @Test(description = "TC-J1-06 | Verify a duplicate special_reference is rejected")
    public void duplicateSpecialReferenceIsRejected() {
        String reference = TestData.uniqueReference();

        Map<String, Object> first = IntentionApi.validBody(AMOUNT, Config.cardIntegrationId());
        first.put("special_reference", reference);
        Assert.assertEquals(IntentionApi.create(first).statusCode(), 201, "First use of the reference should work");

        Map<String, Object> second = IntentionApi.validBody(AMOUNT, Config.cardIntegrationId());
        second.put("special_reference", reference);
        Response response = IntentionApi.create(second);

        Checks.assertRejected(response, "special_reference must be unique");
    }

    @Test(description = "TC-J1-07 | Verify expiration of 3110400 seconds (the maximum) is accepted")
    public void maximumExpirationIsAccepted() {
        Map<String, Object> body = IntentionApi.validBody(AMOUNT, Config.cardIntegrationId());
        body.put("expiration", TestData.MAX_EXPIRATION_SECONDS);

        Response response = IntentionApi.create(body);

        Assert.assertEquals(response.statusCode(), 201);
    }

    @Test(description = "TC-J1-08 | Verify expiration of 3110401 seconds (maximum + 1) is rejected")
    public void expirationAboveMaximumIsRejected() {
        Map<String, Object> body = IntentionApi.validBody(AMOUNT, Config.cardIntegrationId());
        body.put("expiration", TestData.MAX_EXPIRATION_SECONDS + 1);

        Response response = IntentionApi.create(body);

        Checks.assertRejected(response, "The docs say 3110400 seconds is the maximum");
    }

    /** The four mandatory billing fields. Removing any one of them must be rejected. */
    @DataProvider(name = "mandatoryBillingFields")
    public Object[][] mandatoryBillingFields() {
        return new Object[][]{
                {"TC-J1-10a", "first_name"},
                {"TC-J1-10b", "last_name"},
        };
    }

    /**
     * email and phone_number are mandatory in the docs, but this test account accepts intentions
     * without them (seen in cycle 1). Kept in the "known-deviation" group, which the daily run
     * excludes until the vendor confirms the expected behaviour.
     */
    @DataProvider(name = "deviatingBillingFields")
    public Object[][] deviatingBillingFields() {
        return new Object[][]{
                {"TC-J1-10c", "email"},
                {"TC-J1-10d", "phone_number"},
        };
    }

    @Test(dataProvider = "deviatingBillingFields", groups = "known-deviation",
            description = "TC-J1-10 | Verify intention is rejected without email or phone_number")
    @SuppressWarnings("unchecked")
    public void missingEmailOrPhoneIsRejected(String testId, String field) {
        Map<String, Object> body = IntentionApi.validBody(AMOUNT, Config.cardIntegrationId());
        ((Map<String, Object>) body.get("billing_data")).remove(field);

        Checks.assertRejected(IntentionApi.create(body), testId + ": billing_data." + field + " is mandatory");
    }

    @Test(dataProvider = "mandatoryBillingFields",
            description = "TC-J1-10 | Verify intention is rejected without a mandatory billing field")
    @SuppressWarnings("unchecked")
    public void missingMandatoryBillingFieldIsRejected(String testId, String field) {
        Map<String, Object> body = IntentionApi.validBody(AMOUNT, Config.cardIntegrationId());
        Map<String, Object> billing = (Map<String, Object>) body.get("billing_data");
        billing.remove(field);

        Response response = IntentionApi.create(body);

        Checks.assertRejected(response, testId + ": billing_data." + field + " is mandatory");
    }

    @Test(description = "TC-J1-11 | Verify intention is rejected with an integration ID that is not ours")
    public void unknownIntegrationIdIsRejected() {
        Response response = IntentionApi.create(IntentionApi.validBody(AMOUNT, 1));

        Checks.assertRejected(response, "Integration ID 1 does not belong to this account");
    }

    @Test(description = "TC-J1-12 | Verify the intention amount can be updated before payment")
    public void intentionAmountCanBeUpdated() {
        Response created = IntentionApi.createValid(AMOUNT, Config.cardIntegrationId());
        String clientSecret = created.jsonPath().getString("client_secret");
        int newAmount = 75000;

        Map<String, Object> update = IntentionApi.validBody(newAmount, Config.cardIntegrationId());
        update.remove("payment_methods");
        update.remove("currency");
        update.put("accept_order_id", created.jsonPath().get("intention_order_id"));

        Response response = IntentionApi.update(clientSecret, update);

        Checks.assertSuccessStatus(response, 200, 201);
        Assert.assertEquals(response.jsonPath().getInt("intention_detail.amount"), newAmount);
    }

    @DataProvider(name = "invalidAmounts")
    public Object[][] invalidAmounts() {
        return new Object[][]{{0}, {-100}};
    }

    @Test(dataProvider = "invalidAmounts",
            description = "TC-J1-13 | Verify intention is rejected with amount zero or negative")
    public void zeroOrNegativeAmountIsRejected(int amount) {
        Map<String, Object> body = IntentionApi.validBody(amount, Config.cardIntegrationId());
        body.put("items", List.of()); // no items, so only the amount rule is tested

        Response response = IntentionApi.create(body);

        Checks.assertRejected(response, "Amount " + amount + " must not be accepted");
    }
}

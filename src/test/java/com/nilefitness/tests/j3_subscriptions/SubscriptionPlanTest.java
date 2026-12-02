package com.nilefitness.tests.j3_subscriptions;

import com.nilefitness.api.IntentionApi;
import com.nilefitness.api.SubscriptionApi;
import com.nilefitness.config.Config;
import com.nilefitness.data.TestData;
import com.nilefitness.utils.Checks;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.Map;

/**
 * J3: The monthly gym membership. This class tests the subscription PLAN (the product the gym sells).
 * Subscribing a member to a plan is in SubscriptionLifecycleTest.
 */
public class SubscriptionPlanTest {

    @Test(description = "TC-J3-01 | Verify a monthly plan is created and active")
    public void monthlyPlanIsCreated() {
        Response response = SubscriptionApi.createPlan(SubscriptionApi.validPlanBody(planName()));

        Checks.assertSuccessStatus(response, 200, 201);
        Assert.assertNotNull(response.jsonPath().get("id"));
        Assert.assertEquals(response.jsonPath().getInt("frequency"), 30);
        Assert.assertTrue(response.jsonPath().getBoolean("is_active"));
    }

    /** Docs list these frequencies (in days): 7, 15, 30, 60, 90, 180, 360. */
    @DataProvider(name = "allowedFrequencies")
    public Object[][] allowedFrequencies() {
        return new Object[][]{{7}, {15}, {30}, {60}, {90}, {180}, {360}};
    }

    @Test(dataProvider = "allowedFrequencies",
            description = "TC-J3-02a | Verify every documented frequency is accepted")
    public void allowedFrequencyIsAccepted(int frequency) {
        Map<String, Object> body = SubscriptionApi.validPlanBody(planName());
        body.put("frequency", frequency);

        Checks.assertSuccessStatus(SubscriptionApi.createPlan(body), 200, 201);
    }

    /** Values next to the allowed ones (BVA) and clearly wrong ones (EP). */
    @DataProvider(name = "invalidFrequencies")
    public Object[][] invalidFrequencies() {
        return new Object[][]{{-30}, {29}, {31}, {365}};
    }

    @Test(dataProvider = "invalidFrequencies",
            description = "TC-J3-02b | Verify an undocumented frequency is rejected")
    public void invalidFrequencyIsRejected(int frequency) {
        Map<String, Object> body = SubscriptionApi.validPlanBody(planName());
        body.put("frequency", frequency);

        Checks.assertRejected(SubscriptionApi.createPlan(body), "Frequency " + frequency + " is not in the docs list");
    }

    /** Frequency 0 was accepted in cycle 1. Excluded from the daily run until the vendor confirms. */
    @Test(groups = "known-deviation", description = "TC-J3-02c | Verify frequency 0 is rejected")
    public void zeroFrequencyIsRejected() {
        Map<String, Object> body = SubscriptionApi.validPlanBody(planName());
        body.put("frequency", 0);

        Checks.assertRejected(SubscriptionApi.createPlan(body), "A plan that bills every 0 days makes no sense");
    }

    @Test(description = "TC-J3-03 | Verify a plan can be suspended and resumed")
    public void planSuspendAndResume() {
        Object planId = SubscriptionApi.createPlan(SubscriptionApi.validPlanBody(planName())).jsonPath().get("id");

        Response suspended = SubscriptionApi.suspendPlan(planId);
        Assert.assertEquals(suspended.statusCode(), 200);
        Assert.assertFalse(suspended.jsonPath().getBoolean("is_active"));

        Response resumed = SubscriptionApi.resumePlan(planId);
        Assert.assertEquals(resumed.statusCode(), 200);
        Assert.assertTrue(resumed.jsonPath().getBoolean("is_active"));
    }

    @Test(description = "TC-J3-04 | Verify subscribing to a suspended plan is rejected")
    public void subscribingToSuspendedPlanIsRejected() {
        Object planId = SubscriptionApi.createPlan(SubscriptionApi.validPlanBody(planName())).jsonPath().get("id");
        SubscriptionApi.suspendPlan(planId);

        Map<String, Object> body = IntentionApi.validBody(50000, Config.cardIntegrationId());
        body.put("subscription_plan_id", planId);
        Response response = IntentionApi.create(body);

        Checks.assertRejected(response, "A member must not join a suspended plan");
    }

    private String planName() {
        return "Nile Fitness Monthly " + TestData.uniqueReference();
    }
}

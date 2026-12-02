package com.nilefitness.api;

import com.nilefitness.config.Config;
import io.restassured.response.Response;

import java.util.HashMap;
import java.util.Map;

/**
 * Subscription Module: the monthly gym membership.
 * All calls here use a Bearer auth token. Creating the subscription itself is done
 * with the Intention API (see IntentionApi) by adding "subscription_plan_id".
 * Docs: https://developers.paymob.com/paymob-docs/subscription/create-subscription-plan
 *       https://developers.paymob.com/paymob-docs/subscription/subscription-actions
 */
public class SubscriptionApi extends BaseApi {

    private static final String PLANS = "/api/acceptance/subscription-plans";
    private static final String SUBSCRIPTIONS = "/api/acceptance/subscriptions";

    // ---------- Plans ----------

    /** A valid monthly plan. Tests change one field in it. */
    public static Map<String, Object> validPlanBody(String name) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("frequency", 30);
        body.put("amount_cents", 50000);
        body.put("use_transaction_amount", false);
        body.put("is_active", true);
        body.put("plan_type", "rent");
        body.put("integration", Config.motoIntegrationId());
        return body;
    }

    public static Response createPlan(Map<String, Object> body) {
        return withAuthToken().body(body).post(PLANS);
    }

    public static Response listPlans() {
        return withAuthToken().get(PLANS);
    }

    public static Response suspendPlan(Object planId) {
        return withAuthToken().post(PLANS + "/" + planId + "/suspend");
    }

    public static Response resumePlan(Object planId) {
        return withAuthToken().post(PLANS + "/" + planId + "/resume");
    }

    // ---------- Subscriptions ----------

    public static Response details(Object subscriptionId) {
        return withAuthToken().get(SUBSCRIPTIONS + "/" + subscriptionId);
    }

    public static Response suspend(Object subscriptionId) {
        return withAuthToken().post(SUBSCRIPTIONS + "/" + subscriptionId + "/suspend");
    }

    public static Response resume(Object subscriptionId) {
        return withAuthToken().post(SUBSCRIPTIONS + "/" + subscriptionId + "/resume");
    }

    public static Response cancel(Object subscriptionId) {
        return withAuthToken().post(SUBSCRIPTIONS + "/" + subscriptionId + "/cancel");
    }

    public static Response update(Object subscriptionId, int amountCents, String nextBilling) {
        Map<String, Object> body = new HashMap<>();
        body.put("amount_cents", amountCents);
        if (nextBilling != null) {
            body.put("next_billing", nextBilling);
        }
        return withAuthToken().body(body).put(SUBSCRIPTIONS + "/" + subscriptionId);
    }

    public static Response listCards(Object subscriptionId) {
        return withAuthToken().get(SUBSCRIPTIONS + "/" + subscriptionId + "/card-tokens");
    }

    public static Response lastTransaction(Object subscriptionId) {
        return withAuthToken().get(SUBSCRIPTIONS + "/" + subscriptionId + "/last-transaction");
    }

    public static Response transactions(Object subscriptionId) {
        return withAuthToken().get(SUBSCRIPTIONS + "/" + subscriptionId + "/transactions");
    }
}

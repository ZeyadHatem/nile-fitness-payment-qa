package com.nilefitness.tests.j3_subscriptions;

import com.nilefitness.api.IntentionApi;
import com.nilefitness.api.SubscriptionApi;
import com.nilefitness.api.WebhookSiteApi;
import com.nilefitness.config.Config;
import com.nilefitness.data.TestData;
import com.nilefitness.flows.CardFlows;
import com.nilefitness.ui.Browser;
import com.nilefitness.utils.Checks;
import com.nilefitness.utils.HmacUtil;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.util.Map;

/**
 * J3: A member joins the monthly membership and the gym manages it (pause, resume, change, cancel).
 *
 * Setup (once for the class):
 * 1. Create a plan whose webhook_url is a fresh webhook.site inbox.
 * 2. The member pays the first month with the test card and passes 3DS (Chrome).
 * 3. Paymob creates the subscription and sends a "Subscription Created" callback with its ID.
 *
 * The tests run in a fixed order (priority) because they move one subscription through its states.
 * Cancel is last because a cancelled subscription cannot come back.
 */
public class SubscriptionLifecycleTest {

    private static final int FIRST_PAYMENT = 50000;

    private String inbox;
    private Object subscriptionId;
    private Map<String, String> createdCallback;

    @BeforeClass
    public void memberJoinsThePlan() {
        inbox = WebhookSiteApi.createInbox();

        Map<String, Object> plan = SubscriptionApi.validPlanBody("Nile Fitness Monthly " + TestData.uniqueReference());
        plan.put("webhook_url", WebhookSiteApi.inboxUrl(inbox));
        Object planId = SubscriptionApi.createPlan(plan).jsonPath().get("id");

        Map<String, Object> intention = IntentionApi.validBody(FIRST_PAYMENT, Config.cardIntegrationId());
        intention.put("subscription_plan_id", planId);

        WebDriver driver = Browser.start();
        try {
            CardFlows.payWithTestCardAndApprove(driver, intention, Config.cardIntegrationId());
        } finally {
            Browser.quit(driver);
        }

        createdCallback = WebhookSiteApi.waitForCallbackWhere(inbox, "trigger_type", "Subscription Created", 90);
        if (createdCallback == null) {
            throw new SkipException("No 'Subscription Created' callback arrived within 90 seconds");
        }
        subscriptionId = new JsonPath(createdCallback.get("body")).get("subscription_data.id");
    }

    @Test(priority = 1, description = "TC-J3-05 | Verify subscribing with a 3DS card creates an active subscription")
    public void subscriptionIsActive() {
        Response details = SubscriptionApi.details(subscriptionId);

        Assert.assertEquals(details.statusCode(), 200);
        Assert.assertEquals(details.jsonPath().getString("state"), "active");
    }

    @Test(priority = 2, description = "TC-SH-04 | Verify HMAC of the subscription callback")
    public void subscriptionCallbackHmacMatches() {
        JsonPath body = new JsonPath(createdCallback.get("body"));
        String text = HmacUtil.subscriptionString(body.getString("trigger_type"), body.get("subscription_data.id"));
        String calculated = HmacUtil.sign(text, Config.hmacSecret());

        Assert.assertEquals(calculated, body.getString("hmac"));
    }

    @Test(priority = 3, description = "TC-J3-09 | Verify updating the amount and next billing date")
    public void updateAmountAndNextBilling() {
        String nextMonth = LocalDate.now().plusDays(40).toString();

        Response update = SubscriptionApi.update(subscriptionId, 45000, nextMonth);

        Assert.assertEquals(update.statusCode(), 200);
        Response details = SubscriptionApi.details(subscriptionId);
        Assert.assertEquals(details.jsonPath().getInt("amount_cents"), 45000);
        Assert.assertEquals(details.jsonPath().getString("next_billing"), nextMonth);
    }

    @Test(priority = 4, description = "TC-J3-10 | Verify next_billing in the past is rejected")
    public void nextBillingInThePastIsRejected() {
        String yesterday = LocalDate.now().minusDays(1).toString();

        Response update = SubscriptionApi.update(subscriptionId, 45000, yesterday);

        Checks.assertRejected(update, "Docs: next_billing accepts future dates only");
    }

    @Test(priority = 5, description = "TC-J3-16 | Verify the transactions list contains the first payment")
    public void transactionsContainFirstPayment() {
        Response transactions = SubscriptionApi.transactions(subscriptionId);
        Response last = SubscriptionApi.lastTransaction(subscriptionId);

        Assert.assertEquals(transactions.statusCode(), 200);
        Assert.assertEquals(last.statusCode(), 200);
        Assert.assertTrue(transactions.asString().contains(last.jsonPath().getString("id")),
                "The last transaction must be in the list");
    }

    @Test(priority = 6, description = "TC-J3-06 | Verify subscription suspend then resume")
    public void suspendThenResume() {
        Assert.assertEquals(SubscriptionApi.suspend(subscriptionId).statusCode(), 200);
        Assert.assertEquals(SubscriptionApi.details(subscriptionId).jsonPath().getString("state"), "suspended");

        Assert.assertEquals(SubscriptionApi.resume(subscriptionId).statusCode(), 200);
        Assert.assertEquals(SubscriptionApi.details(subscriptionId).jsonPath().getString("state"), "active");
    }

    @Test(priority = 7, description = "TC-J3-08 | Verify suspending an already suspended subscription is rejected")
    public void suspendTwiceIsRejected() {
        SubscriptionApi.suspend(subscriptionId);

        Response second = SubscriptionApi.suspend(subscriptionId);

        Checks.assertRejected(second, "It is already suspended");
        SubscriptionApi.resume(subscriptionId);
    }

    @Test(priority = 8, description = "TC-J3-07 | Verify resume after cancel is rejected")
    public void resumeAfterCancelIsRejected() {
        Assert.assertEquals(SubscriptionApi.cancel(subscriptionId).statusCode(), 200);

        Response resume = SubscriptionApi.resume(subscriptionId);

        Checks.assertRejected(resume, "A cancelled subscription cannot come back");
        Assert.assertEquals(SubscriptionApi.details(subscriptionId).jsonPath().getString("state"), "canceled");
    }
}

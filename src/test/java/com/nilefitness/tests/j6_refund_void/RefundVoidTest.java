package com.nilefitness.tests.j6_refund_void;

import com.nilefitness.api.InquiryApi;
import com.nilefitness.api.ManagePaymentsApi;
import com.nilefitness.api.WebhookSiteApi;
import com.nilefitness.config.Config;
import com.nilefitness.flows.PaymentFlows;
import com.nilefitness.utils.Checks;
import com.nilefitness.utils.HmacUtil;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.util.Map;

/**
 * J6: A member cancels and wants the money back.
 * Paymob product: Refund and Void.
 *
 * Every test makes its own fresh paid transaction (MOTO, 500 EGP) so tests never affect each other.
 * Many tests here use State Transition: paid -> partly refunded -> fully refunded, or paid -> voided.
 */
public class RefundVoidTest {

    private static final int PAID = 50000;     // 500 EGP
    private static final int PART = 20000;     // 200 EGP
    private static final int REST = PAID - PART;

    @Test(description = "TC-J6-01 | Verify partial refund of 200 EGP from 500 EGP")
    public void partialRefund() {
        Object transactionId = newPaidTransaction();

        Response refund = ManagePaymentsApi.refund(transactionId, PART);

        Assert.assertTrue(refund.jsonPath().getBoolean("success"), "Partial refund should succeed");
        Response inquiry = InquiryApi.byTransactionId(transactionId);
        Assert.assertEquals(inquiry.jsonPath().getInt("refunded_amount_cents"), PART);
    }

    @Test(description = "TC-J6-02 | Verify refund of the remaining 300 EGP marks the transaction as refunded")
    public void refundTheRest() {
        Object transactionId = newPaidTransaction();
        ManagePaymentsApi.refund(transactionId, PART);

        Response refund = ManagePaymentsApi.refund(transactionId, REST);

        Assert.assertTrue(refund.jsonPath().getBoolean("success"));
        Response inquiry = InquiryApi.byTransactionId(transactionId);
        Assert.assertEquals(inquiry.jsonPath().getInt("refunded_amount_cents"), PAID);
        Assert.assertTrue(inquiry.jsonPath().getBoolean("is_refunded"));
    }

    @Test(description = "TC-J6-03 | Verify refund after a full refund is rejected (even 1 piaster)")
    public void refundAfterFullRefundIsRejected() {
        Object transactionId = newPaidTransaction();
        ManagePaymentsApi.refund(transactionId, PAID);

        Response refund = ManagePaymentsApi.refund(transactionId, 1);

        Checks.assertMoneyActionRefused(refund, "Nothing is left to refund");
    }

    @Test(description = "TC-J6-04 | Verify refund of 50001 on a 50000 transaction is rejected")
    public void refundAboveAmountIsRejected() {
        Object transactionId = newPaidTransaction();

        Response refund = ManagePaymentsApi.refund(transactionId, PAID + 1);

        Checks.assertMoneyActionRefused(refund, "Refund must not be more than the paid amount");
    }

    @Test(description = "TC-J6-05 | Verify refund of zero is rejected")
    public void zeroRefundIsRejected() {
        Object transactionId = newPaidTransaction();

        Response refund = ManagePaymentsApi.refund(transactionId, 0);

        Checks.assertMoneyActionRefused(refund, "A zero refund makes no sense");
    }

    @Test(description = "TC-J6-06 | Verify void of a same-day transaction")
    public void voidSameDayTransaction() {
        Object transactionId = newPaidTransaction();

        Response voided = ManagePaymentsApi.voidTransaction(transactionId);

        Assert.assertTrue(voided.jsonPath().getBoolean("success"), "Void should succeed on the same day");
        Response inquiry = InquiryApi.byTransactionId(transactionId);
        Assert.assertTrue(inquiry.jsonPath().getBoolean("is_voided"));
    }

    @Test(description = "TC-J6-07 | Verify refund after void is rejected")
    public void refundAfterVoidIsRejected() {
        Object transactionId = newPaidTransaction();
        ManagePaymentsApi.voidTransaction(transactionId);

        Response refund = ManagePaymentsApi.refund(transactionId, PART);

        Checks.assertMoneyActionRefused(refund, "A voided transaction has no money to refund");
    }

    @Test(description = "TC-J6-08 | Verify void after a partial refund is rejected")
    public void voidAfterPartialRefundIsRejected() {
        Object transactionId = newPaidTransaction();
        ManagePaymentsApi.refund(transactionId, PART);

        Response voided = ManagePaymentsApi.voidTransaction(transactionId);

        Checks.assertMoneyActionRefused(voided, "Void is for the full amount, part was already refunded");
    }

    /**
     * Observed in cycle 3: the refund callback is not sent to the intention's notification_url.
     * It goes to the callback URL configured on the integration in the dashboard, which CI cannot read.
     * So this case is checked manually and kept out of the daily run (group "manual-check").
     */
    @Test(groups = "manual-check",
            description = "TC-J6-10 | Verify the refund callback is authentic and linked to the payment")
    public void refundCallbackIsAuthentic() {
        String inbox = WebhookSiteApi.createInbox();
        Response payment = PaymentFlows.newMotoPayment(PAID, WebhookSiteApi.inboxUrl(inbox));

        Response refund = ManagePaymentsApi.refund(payment.jsonPath().get("id"), PART);
        Assert.assertTrue(refund.jsonPath().getBoolean("success"));

        Map<String, String> callback = WebhookSiteApi.waitForTransactionCallback(
                inbox, refund.jsonPath().get("id"), 60);
        if (callback == null) {
            throw new SkipException("No refund callback arrived on the notification URL within 60 seconds");
        }
        Map<String, Object> obj = new JsonPath(callback.get("body")).getMap("obj");

        Assert.assertTrue(HmacUtil.isValidTransaction(obj, callback.get("hmac"), Config.hmacSecret()));
        Assert.assertEquals(obj.get("has_parent_transaction"), true, "A refund is linked to its payment");
    }

    private Object newPaidTransaction() {
        return PaymentFlows.newMotoPayment(PAID).jsonPath().get("id");
    }
}

package com.nilefitness.flows;

import com.nilefitness.api.IntentionApi;
import com.nilefitness.api.InquiryApi;
import com.nilefitness.api.PaymentApi;
import com.nilefitness.ui.Browser;
import com.nilefitness.ui.pages.ThreeDsPage;
import io.restassured.response.Response;
import org.openqa.selenium.WebDriver;

import java.util.Map;

/**
 * Card payments that need the customer to pass 3D Secure in a browser.
 * Used by J5 (Auth/Capture) and J3 (first subscription payment).
 *
 * The steps:
 * 1. Create an intention (body is given by the test).
 * 2. Send the Pay request with the public test card. Paymob answers "pending" + a 3DS page URL.
 * 3. Open that page in Chrome and approve.
 * 4. Ask the Inquiry API until the transaction is no longer pending.
 */
public class CardFlows {

    /** @return the final Inquiry response of the transaction */
    public static Response payWithTestCardAndApprove(WebDriver driver, Map<String, Object> intentionBody, int integrationId) {
        Response intention = IntentionApi.create(intentionBody);
        if (intention.statusCode() != 201) {
            throw new IllegalStateException("Intention failed: " + intention.asString());
        }
        String paymentKey = IntentionApi.paymentKeyFor(intention, integrationId);

        Response payment = PaymentApi.payWithTestCard(paymentKey);
        String threeDsUrl = PaymentApi.redirectUrlOf(payment);
        if (threeDsUrl == null) {
            throw new IllegalStateException("No 3DS page in the pay response: " + payment.asString());
        }

        try {
            new ThreeDsPage(driver).open(threeDsUrl).approve();
        } finally {
            Browser.saveEvidence(driver, "3ds-" + payment.jsonPath().getString("id"));
        }

        return waitUntilNotPending(payment.jsonPath().get("id"), 60);
    }

    /**
     * Asks the Inquiry API every 3 seconds until "pending" becomes false.
     * Right after 3DS the sandbox sometimes answers HTTP 500 for a few seconds,
     * so a non-200 answer is treated as "not ready yet" and we ask again.
     */
    public static Response waitUntilNotPending(Object transactionId, int maxSeconds) {
        Response inquiry = InquiryApi.byTransactionId(transactionId);
        for (int waited = 0; waited < maxSeconds && !isFinal(inquiry); waited += 3) {
            sleep(3);
            inquiry = InquiryApi.byTransactionId(transactionId);
        }
        return inquiry;
    }

    private static boolean isFinal(Response inquiry) {
        return inquiry.statusCode() == 200 && !inquiry.jsonPath().getBoolean("pending");
    }

    private static void sleep(int seconds) {
        try {
            Thread.sleep(seconds * 1000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

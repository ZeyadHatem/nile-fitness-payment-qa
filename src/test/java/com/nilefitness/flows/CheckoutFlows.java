package com.nilefitness.flows;

import com.nilefitness.api.IntentionApi;
import com.nilefitness.api.InquiryApi;
import com.nilefitness.config.Config;
import com.nilefitness.ui.Browser;
import com.nilefitness.ui.pages.CheckoutPage;
import com.nilefitness.ui.pages.ThreeDsPage;
import io.restassured.response.Response;
import org.openqa.selenium.WebDriver;

import java.util.List;
import java.util.Map;

/**
 * A member paying on the Unified Checkout page, the way a real customer does.
 */
public class CheckoutFlows {

    /** What we know after a checkout payment. */
    public static class Result {
        public String resultPageText;   // "Approved" or a decline message
        public Object orderId;          // Paymob order ID of the intention
        public Response transaction;    // final Inquiry response
    }

    /**
     * Creates a card intention, pays it on the checkout page with the public test card,
     * passes 3DS, and waits until the transaction is final.
     */
    public static Result payOnCheckout(WebDriver driver, int amountCents, boolean saveCard) {
        Response intention = IntentionApi.createValid(amountCents, Config.cardIntegrationId());
        String url = IntentionApi.checkoutUrl(Config.publicKey(), intention.jsonPath().getString("client_secret"));

        CheckoutPage checkout = new CheckoutPage(driver).open(url).enterTestCard();
        if (saveCard) {
            checkout.tickSaveCard();
        }
        checkout.pay();

        Result result = new Result();
        try {
            result.resultPageText = new ThreeDsPage(driver).approve();
        } finally {
            Browser.saveEvidence(driver, "checkout-result-" + intention.jsonPath().getString("intention_order_id"));
        }
        result.orderId = intention.jsonPath().get("intention_order_id");

        Response last = InquiryApi.byOrderIdWhenAvailable(result.orderId, 30);
        result.transaction = CardFlows.waitUntilNotPending(last.jsonPath().get("id"), 60);
        return result;
    }

    /**
     * Saves the public test card through a real checkout payment and returns its card token.
     * The token is read back with the Card Token Inquiry API (by order ID).
     */
    public static String saveTestCard(WebDriver driver) {
        Result result = payOnCheckout(driver, 1000, true);
        List<Map<String, Object>> tokens = InquiryApi.cardTokensByOrderId(result.orderId).jsonPath().getList("");
        if (tokens == null || tokens.isEmpty()) {
            throw new IllegalStateException("No card token was saved for order " + result.orderId);
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> obj = (Map<String, Object>) tokens.get(0).get("obj");
        return String.valueOf(obj.get("token"));
    }
}

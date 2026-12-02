package com.nilefitness.api;

import com.nilefitness.data.TestData;
import io.restassured.response.Response;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Intention API: the first request of every payment.
 * Docs: https://developers.paymob.com/paymob-docs/intention-apis/create-intention
 *       https://developers.paymob.com/paymob-docs/intention-apis/update-intention
 */
public class IntentionApi extends BaseApi {

    /**
     * A valid intention body. Tests change one field in it to test one rule.
     * @param amountCents    total amount in cents (50000 = 500 EGP)
     * @param integrationIds the payment methods to show on the checkout page
     */
    public static Map<String, Object> validBody(int amountCents, int... integrationIds) {
        Map<String, Object> body = new HashMap<>();
        body.put("amount", amountCents);
        body.put("currency", "EGP");
        body.put("payment_methods", toList(integrationIds));
        body.put("items", TestData.oneItem(amountCents));
        body.put("billing_data", TestData.billingData());
        body.put("special_reference", TestData.uniqueReference());
        return body;
    }

    public static Response create(Map<String, Object> body) {
        return withSecretKey()
                .body(body)
                .post("/v1/intention/");
    }

    /** Creates a valid intention and fails right away if Paymob does not accept it. */
    public static Response createValid(int amountCents, int... integrationIds) {
        Response response = create(validBody(amountCents, integrationIds));
        if (response.statusCode() != 201) {
            throw new IllegalStateException("Creating a valid intention failed. Status: "
                    + response.statusCode() + " Body: " + response.asString());
        }
        return response;
    }

    public static Response update(String clientSecret, Map<String, Object> body) {
        return withSecretKey()
                .body(body)
                .put("/v1/intention/" + clientSecret + "/");
    }

    /** Builds the Unified Checkout URL that the customer opens to pay. */
    public static String checkoutUrl(String publicKey, String clientSecret) {
        return "https://eg.checkout.paymob.com/?publicKey=" + publicKey + "&clientSecret=" + clientSecret;
    }

    /** The intention response has one payment key per integration. This finds the one we need. */
    public static String paymentKeyFor(Response intention, int integrationId) {
        List<Map<String, Object>> keys = intention.jsonPath().getList("payment_keys");
        for (Map<String, Object> key : keys) {
            if (String.valueOf(key.get("integration")).equals(String.valueOf(integrationId))) {
                return String.valueOf(key.get("key"));
            }
        }
        throw new IllegalStateException("No payment key for integration " + integrationId);
    }

    private static List<Integer> toList(int... ids) {
        List<Integer> list = new java.util.ArrayList<>();
        for (int id : ids) {
            list.add(id);
        }
        return list;
    }
}

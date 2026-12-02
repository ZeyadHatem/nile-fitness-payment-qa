package com.nilefitness.api;

import com.nilefitness.config.Config;
import com.nilefitness.data.TestData;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * QuickLinks (Payment Links): a link the trainer sends to a member on WhatsApp.
 * This API uses form-data (not JSON) and a Bearer auth token.
 * Docs: https://developers.paymob.com/paymob-docs/quicklink-apis/create-quicklink
 *       https://developers.paymob.com/paymob-docs/quicklink-apis/cancel-quicklink
 */
public class PaymentLinkApi extends BaseApi {

    /** A valid set of form fields. Tests change one of them. */
    public static Map<String, String> validForm(int amountCents) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("amount_cents", String.valueOf(amountCents));
        form.put("payment_methods", String.valueOf(Config.cardIntegrationId()));
        form.put("is_live", "false");
        form.put("full_name", "Omar Hassan");
        form.put("email", "member@nilefitness.test");
        form.put("phone_number", "+201000000000");
        form.put("description", "Nile Fitness personal training - 8 sessions");
        form.put("reference_id", TestData.uniqueReference());
        return form;
    }

    public static Response create(Map<String, String> form) {
        RequestSpecification request = RestAssured.given()
                .baseUri(Config.BASE_URL)
                .header("Authorization", "Bearer " + AuthApi.getToken())
                .contentType("multipart/form-data")
                .filter(new ReportFilter());

        for (Map.Entry<String, String> field : form.entrySet()) {
            request.multiPart(field.getKey(), field.getValue());
        }
        return request.post("/api/ecommerce/payment-links");
    }

    public static Response cancel(Object paymentLinkId) {
        return withAuthToken()
                .body(Map.of("payment_link_id", String.valueOf(paymentLinkId)))
                .post("/api/ecommerce/payment-links/cancel");
    }
}

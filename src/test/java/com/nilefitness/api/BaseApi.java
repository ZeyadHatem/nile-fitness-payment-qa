package com.nilefitness.api;

import com.nilefitness.config.Config;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

/**
 * Starting point for every request to Paymob.
 * It sets the base URL, sends and expects JSON, and attaches every request
 * and response to the Allure report (with all secrets hidden, see ReportFilter).
 *
 * Paymob uses three kinds of authentication. Each API class picks the one it needs:
 * - withSecretKey():  header "Authorization: Token egy_sk_test_..."  (Intention, Refund, Void, Capture)
 * - withAuthToken():  header "Authorization: Bearer <token>"         (Payment Links, Subscriptions, Inquiry)
 * - noAuth():         nothing                                         (Pay request, uses a payment key in the body)
 */
public class BaseApi {

    protected static RequestSpecification noAuth() {
        return RestAssured.given()
                .baseUri(Config.BASE_URL)
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .filter(new ReportFilter());
    }

    protected static RequestSpecification withSecretKey() {
        return noAuth().header("Authorization", "Token " + Config.secretKey());
    }

    protected static RequestSpecification withAuthToken() {
        return noAuth().header("Authorization", "Bearer " + AuthApi.getToken());
    }
}

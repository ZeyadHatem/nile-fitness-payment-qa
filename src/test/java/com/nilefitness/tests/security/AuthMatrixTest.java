package com.nilefitness.tests.security;

import com.nilefitness.api.IntentionApi;
import com.nilefitness.api.ReportFilter;
import com.nilefitness.config.Config;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.Map;

/**
 * Security: can someone call the payment APIs without the right credentials?
 *
 * We try 5 endpoints with 4 kinds of mistakes. Every request must be refused
 * with 401 or 403, and must not return any payment data.
 * Only our own test account is used, and only invalid credentials are sent.
 */
public class AuthMatrixTest {

    private static final String RANDOM = "random-value-123456";

    /**
     * The third column is a description of the header, not the real value,
     * so that no key ever appears in the test report.
     */
    @DataProvider(name = "badAuth")
    public Object[][] badAuth() {
        return new Object[][]{
                // id,          endpoint,           what we send as Authorization
                {"SEC-A01", "createIntention",    "none"},
                {"SEC-A02", "refund",             "none"},
                {"SEC-A03", "createPaymentLink",  "none"},
                {"SEC-A04", "subscriptionDetails", "none"},
                {"SEC-A05", "inquiry",            "none"},

                {"SEC-A06", "createIntention",    "Token random"},
                {"SEC-A07", "refund",             "Token random"},
                {"SEC-A08", "createPaymentLink",  "Bearer random"},
                {"SEC-A09", "subscriptionDetails", "Bearer random"},
                {"SEC-A10", "inquiry",            "Bearer random"},

                {"SEC-A11", "createIntention",    "Token public key"},
                {"SEC-A12", "refund",             "Token public key"},

                {"SEC-A15", "createPaymentLink",  "Token secret key"},
                {"SEC-A16", "subscriptionDetails", "Token secret key"},
        };
    }

    @Test(dataProvider = "badAuth",
            description = "TC-SEC-A | Verify requests with missing or wrong credentials are refused")
    public void badCredentialsAreRefused(String id, String endpoint, String authKind) {
        Response response = send(endpoint, buildHeader(authKind));

        int status = response.statusCode();
        Assert.assertTrue(status == 401 || status == 403,
                id + ": expected 401 or 403 but got " + status);

        String body = response.asString();
        Assert.assertFalse(body.contains("client_secret"), id + ": no payment data may be returned");
        Assert.assertFalse(body.contains("amount_cents"), id + ": no payment data may be returned");
    }

    /** Turns the description into the real header value. Returns null for "none". */
    private String buildHeader(String authKind) {
        switch (authKind) {
            case "none":             return null;
            case "Token random":     return "Token " + RANDOM;
            case "Bearer random":    return "Bearer " + RANDOM;
            case "Token public key": return "Token " + Config.publicKey();
            case "Token secret key": return "Token " + Config.secretKey();
            default: throw new IllegalArgumentException("Unknown auth kind " + authKind);
        }
    }

    private Response send(String endpoint, String authHeader) {
        RequestSpecification request = RestAssured.given()
                .baseUri(Config.BASE_URL)
                .contentType(ContentType.JSON)
                .filter(new ReportFilter());
        if (authHeader != null) {
            request.header("Authorization", authHeader);
        }

        switch (endpoint) {
            case "createIntention":
                return request.body(IntentionApi.validBody(10000, Config.cardIntegrationId())).post("/v1/intention/");
            case "refund":
                return request.body(Map.of("transaction_id", 1, "amount_cents", 100))
                        .post("/api/acceptance/void_refund/refund");
            case "createPaymentLink":
                return request.contentType("multipart/form-data")
                        .multiPart("amount_cents", "10000")
                        .multiPart("payment_methods", String.valueOf(Config.cardIntegrationId()))
                        .multiPart("is_live", "false")
                        .post("/api/ecommerce/payment-links");
            case "subscriptionDetails":
                return request.get("/api/acceptance/subscriptions/1");
            case "inquiry":
                return request.get("/api/acceptance/transactions/1");
            default:
                throw new IllegalArgumentException("Unknown endpoint " + endpoint);
        }
    }
}

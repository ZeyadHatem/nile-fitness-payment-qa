package com.nilefitness.utils;

import io.restassured.response.Response;
import org.testng.Assert;

/**
 * Small assertions we repeat in many tests.
 */
public class Checks {

    /** The request must be refused with a client error (any 4xx status). */
    public static void assertRejected(Response response, String why) {
        int status = response.statusCode();
        Assert.assertTrue(status >= 400 && status < 500,
                why + " - expected a 4xx status but got " + status + ". Body: " + shorten(response.asString()));
    }

    /**
     * A money action (refund, void, capture, pay) must not succeed.
     * Paymob can refuse in two ways: a 4xx status, or a 200 with "success": false.
     * Both are acceptable, as long as no money moves.
     */
    public static void assertMoneyActionRefused(Response response, String why) {
        int status = response.statusCode();
        if (status >= 400 && status < 500) {
            return;
        }
        Boolean success = response.jsonPath().get("success");
        Assert.assertEquals(success, Boolean.FALSE,
                why + " - expected 4xx or success=false but got status " + status
                        + ". Body: " + shorten(response.asString()));
    }

    /** A request that should work must return one of the success statuses. */
    public static void assertSuccessStatus(Response response, int... allowed) {
        int status = response.statusCode();
        for (int code : allowed) {
            if (status == code) {
                return;
            }
        }
        Assert.fail("Unexpected status " + status + ". Body: " + shorten(response.asString()));
    }

    private static String shorten(String text) {
        return text.length() > 500 ? text.substring(0, 500) + "..." : text;
    }
}

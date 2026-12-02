package com.nilefitness.api;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;

import java.util.List;
import java.util.Map;

/**
 * webhook.site plays the role of the gym's server that receives Paymob callbacks.
 *
 * GitHub Actions cannot receive requests from the internet, so each test run:
 * 1. Creates one inbox on webhook.site for the whole run.
 * 2. Sends its URL to Paymob as "notification_url".
 * 3. Reads the callbacks that arrived in the inbox through the webhook.site API.
 */
public class WebhookSiteApi {

    private static final String BASE = "https://webhook.site";

    private static String sharedInbox;

    /**
     * Returns the inbox for this test run. It is created once and reused by all tests,
     * which is safe because every test looks for its own transaction ID.
     * (Creating many inboxes quickly can hit webhook.site's free limits.)
     */
    public static synchronized String createInbox() {
        if (sharedInbox == null) {
            Response response = RestAssured.given()
                    .baseUri(BASE)
                    .accept(ContentType.JSON)
                    .post("/token");
            sharedInbox = response.jsonPath().getString("uuid");
            if (sharedInbox == null) {
                throw new IllegalStateException("webhook.site did not create an inbox. Status: " + response.statusCode());
            }
        }
        return sharedInbox;
    }

    /** The URL that Paymob should call. */
    public static String inboxUrl(String inboxId) {
        return BASE + "/" + inboxId;
    }

    /**
     * Waits until a POST callback for this transaction arrives and returns it.
     * Paymob sends callbacks a few seconds after the payment, so we check every 3 seconds.
     *
     * @return a map with two keys: "body" (the JSON text) and "hmac" (from the query string),
     *         or null if nothing arrived in time
     */
    public static Map<String, String> waitForTransactionCallback(String inboxId, Object transactionId, int maxSeconds) {
        for (int waited = 0; waited <= maxSeconds; waited += 3) {
            List<Map<String, Object>> requests = latestRequests(inboxId);
            for (Map<String, Object> request : requests) {
                if (!"POST".equals(request.get("method"))) {
                    continue;
                }
                String body = String.valueOf(request.get("content"));
                JsonPath json = new JsonPath(body);
                String id = json.getString("obj.id");
                if (String.valueOf(transactionId).equals(id)) {
                    return Map.of("body", body, "hmac", readHmac(request));
                }
            }
            sleep(3);
        }
        return null;
    }

    /**
     * Waits for a POST callback where a JSON field has a given value.
     * Examples: ("type", "TOKEN") for a card token callback,
     *           ("trigger_type", "Subscription Created") for a new subscription.
     */
    public static Map<String, String> waitForCallbackWhere(String inboxId, String field, String value, int maxSeconds) {
        for (int waited = 0; waited <= maxSeconds; waited += 3) {
            for (Map<String, Object> request : latestRequests(inboxId)) {
                if (!"POST".equals(request.get("method"))) {
                    continue;
                }
                String body = String.valueOf(request.get("content"));
                if (value.equals(new JsonPath(body).getString(field))) {
                    return Map.of("body", body, "hmac", readHmac(request));
                }
            }
            sleep(3);
        }
        return null;
    }

    private static List<Map<String, Object>> latestRequests(String inboxId) {
        Response response = RestAssured.given()
                .baseUri(BASE)
                .accept(ContentType.JSON)
                .queryParam("sorting", "newest")
                .get("/token/" + inboxId + "/requests");
        List<Map<String, Object>> data = response.statusCode() == 200 ? response.jsonPath().getList("data") : null;
        return data != null ? data : List.of();
    }

    @SuppressWarnings("unchecked")
    private static String readHmac(Map<String, Object> request) {
        Object query = request.get("query");
        if (query instanceof Map) {
            Object hmac = ((Map<String, Object>) query).get("hmac");
            if (hmac != null) {
                return String.valueOf(hmac);
            }
        }
        // Some callbacks (subscriptions) send the hmac inside the JSON body
        return new JsonPath(String.valueOf(request.get("content"))).getString("hmac");
    }

    private static void sleep(int seconds) {
        try {
            Thread.sleep(seconds * 1000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

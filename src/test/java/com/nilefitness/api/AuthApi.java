package com.nilefitness.api;

import com.nilefitness.config.Config;
import io.restassured.response.Response;

import java.util.Map;

/**
 * Authentication Request (Generate Auth Token).
 * Docs: https://developers.paymob.com/paymob-docs/authentication-request-generate-auth-token-1
 */
public class AuthApi extends BaseApi {

    private static String cachedToken;

    /** Sends the API key and returns the full response. */
    public static Response requestToken(String apiKey) {
        return noAuth()
                .body(Map.of("api_key", apiKey))
                .post("/api/auth/tokens");
    }

    /** Used by ReportFilter to hide the token in reports. */
    public static String currentTokenOrNull() {
        return cachedToken;
    }

    /** Returns a valid auth token. We ask Paymob only once per test run and reuse it. */
    public static String getToken() {
        if (cachedToken == null) {
            Response response = requestToken(Config.apiKey());
            if (response.statusCode() != 201 && response.statusCode() != 200) {
                throw new IllegalStateException("Could not get auth token. Status: " + response.statusCode());
            }
            cachedToken = response.jsonPath().getString("token");
        }
        return cachedToken;
    }
}

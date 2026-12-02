package com.nilefitness.api;

import com.nilefitness.config.Config;
import io.qameta.allure.Allure;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;

import java.util.ArrayList;
import java.util.List;

/**
 * Adds every request and response to the Allure report, so a failed test shows exactly
 * what was sent and what came back.
 *
 * IMPORTANT: before anything is written to the report, all keys and tokens are replaced
 * with "*****". The report is uploaded to GitHub, so it must never contain a secret.
 */
public class ReportFilter implements Filter {

    private static final String MASK = "*****";

    @Override
    public Response filter(FilterableRequestSpecification request,
                           FilterableResponseSpecification responseSpec,
                           FilterContext context) {
        Response response = context.next(request, responseSpec);

        String requestText = request.getMethod() + " " + request.getURI() + "\n\n"
                + "Headers:\n" + request.getHeaders() + "\n\n"
                + "Body:\n" + (request.getBody() == null ? "(none)" : String.valueOf((Object) request.getBody()));

        String responseText = "Status: " + response.getStatusLine() + "\n\n"
                + "Body:\n" + response.asPrettyString();

        String title = request.getMethod() + " " + request.getDerivedPath();
        Allure.addAttachment(title + " - request", "text/plain", mask(requestText), "txt");
        Allure.addAttachment(title + " - response", "text/plain", mask(responseText), "txt");

        return response;
    }

    /**
     * Replaces every known secret in the text with *****.
     * It also hides the values of fields that always hold a token,
     * for example the new auth token in the response of /api/auth/tokens.
     */
    public static String mask(String text) {
        for (String secret : secretsToHide()) {
            text = text.replace(secret, MASK);
        }
        return text.replaceAll("\"(token|auth_token|api_key|key|hmac)\"(\\s*):(\\s*)\"[^\"]*\"",
                "\"$1\"$2:$3\"" + MASK + "\"");
    }

    private static List<String> secretsToHide() {
        List<String> secrets = new ArrayList<>();
        addIfPresent(secrets, Config.getOptional("PAYMOB_API_KEY"));
        addIfPresent(secrets, Config.getOptional("PAYMOB_SECRET_KEY"));
        addIfPresent(secrets, Config.getOptional("PAYMOB_HMAC_SECRET"));
        addIfPresent(secrets, Config.savedCardToken());
        addIfPresent(secrets, AuthApi.currentTokenOrNull());
        return secrets;
    }

    private static void addIfPresent(List<String> list, String value) {
        if (value != null && value.length() > 6) {
            list.add(value);
        }
    }
}

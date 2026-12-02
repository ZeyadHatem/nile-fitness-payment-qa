package com.nilefitness.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

/**
 * Reads all settings (keys, integration IDs, ...) for the tests.
 *
 * Where the values come from:
 * 1. Environment variables (this is how GitHub Actions passes the secrets).
 * 2. A local file called "local.properties" in the project root, for running on your own machine.
 *    This file is in .gitignore, so it is never pushed to GitHub.
 */
public class Config {

    private static final Properties localFile = loadLocalFile();

    public static final String BASE_URL = "https://accept.paymob.com";
    public static final String CHECKOUT_URL = "https://eg.checkout.paymob.com";

    // Keys from the Paymob dashboard (Test mode)
    public static String apiKey()     { return get("PAYMOB_API_KEY"); }
    public static String secretKey()  { return get("PAYMOB_SECRET_KEY"); }
    public static String publicKey()  { return get("PAYMOB_PUBLIC_KEY"); }
    public static String hmacSecret() { return get("PAYMOB_HMAC_SECRET"); }

    // Integration IDs (Test mode)
    public static int cardIntegrationId()   { return getInt("CARD_INTEGRATION_ID"); }
    public static int motoIntegrationId()   { return getInt("MOTO_INTEGRATION_ID"); }
    public static int authIntegrationId()   { return getInt("AUTH_INTEGRATION_ID"); }
    public static int walletIntegrationId() { return getInt("WALLET_INTEGRATION_ID"); }
    public static int kioskIntegrationId()  { return getInt("KIOSK_INTEGRATION_ID"); }

    /**
     * A card token saved from a real 3DS payment. Needed for MOTO payments.
     * If it is not configured, SavedCardSetup saves a new card at the start of the run.
     */
    private static String savedCardTokenFromThisRun;

    public static String savedCardToken() {
        String configured = getOptional("SAVED_CARD_TOKEN");
        return configured != null ? configured : savedCardTokenFromThisRun;
    }

    public static void useSavedCardToken(String token) {
        savedCardTokenFromThisRun = token;
    }

    public static String get(String name) {
        String value = getOptional(name);
        if (value == null) {
            throw new IllegalStateException("Missing setting: " + name
                    + ". Add it as an environment variable or in local.properties");
        }
        return value;
    }

    public static String getOptional(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            value = localFile.getProperty(name);
        }
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    public static int getInt(String name) {
        return Integer.parseInt(get(name));
    }

    private static Properties loadLocalFile() {
        Properties properties = new Properties();
        try (FileInputStream file = new FileInputStream("local.properties")) {
            properties.load(file);
        } catch (IOException e) {
            // No local file. That is normal on GitHub Actions.
        }
        return properties;
    }
}

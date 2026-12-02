package com.nilefitness.tests.setup;

import com.nilefitness.config.Config;
import com.nilefitness.flows.CheckoutFlows;
import com.nilefitness.ui.Browser;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.BeforeSuite;

/**
 * Runs once before all tests.
 * MOTO, refund, void and security tests need a saved card token. If none is configured,
 * this saves the public test card through one real checkout payment (with "save card" ticked)
 * and shares the token with every test in this run. So the suite never depends on old data.
 */
public class SavedCardSetup {

    @BeforeSuite(alwaysRun = true)
    public void makeSureWeHaveASavedCard() {
        if (Config.savedCardToken() != null) {
            return;
        }
        WebDriver driver = Browser.start();
        try {
            Config.useSavedCardToken(CheckoutFlows.saveTestCard(driver));
            System.out.println("Saved a new test card for this run.");
        } catch (RuntimeException e) {
            // Tests that need the token will be SKIPPED with a clear message
            System.out.println("Could not save a test card: " + e.getMessage());
        } finally {
            Browser.quit(driver);
        }
    }
}

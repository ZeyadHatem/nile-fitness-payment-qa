package com.nilefitness.tests.j1_checkout;

import com.nilefitness.api.IntentionApi;
import com.nilefitness.config.Config;
import com.nilefitness.ui.Browser;
import io.restassured.response.Response;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Exploratory session on the Unified Checkout page (roadmap J1.5).
 * Opens a real checkout page and saves screenshots and HTML of the page and of every frame,
 * so we can study the page before writing its Page Object.
 */
public class CheckoutPageExploreTest {

    private WebDriver driver;

    @BeforeClass
    public void openBrowser() {
        driver = Browser.start();
    }

    @AfterClass(alwaysRun = true)
    public void closeBrowser() {
        Browser.quit(driver);
    }

    @Test(description = "TC-J1-EXP | Explore the Unified Checkout page and save evidence")
    public void exploreCheckoutPage() throws InterruptedException {
        Response intention = IntentionApi.createValid(50000,
                Config.cardIntegrationId(), Config.walletIntegrationId(), Config.kioskIntegrationId());
        String url = IntentionApi.checkoutUrl(Config.publicKey(), intention.jsonPath().getString("client_secret"));

        driver.get(url);
        Thread.sleep(8000); // give the page time to load everything
        Browser.saveEvidence(driver, "checkout-main");

        List<WebElement> frames = driver.findElements(By.tagName("iframe"));
        System.out.println("Checkout page title: " + driver.getTitle() + ", iframes: " + frames.size());
        for (int i = 0; i < frames.size(); i++) {
            System.out.println("iframe " + i + " src=" + frames.get(i).getAttribute("src")
                    + " id=" + frames.get(i).getAttribute("id"));
            driver.switchTo().frame(i);
            Browser.saveEvidence(driver, "checkout-frame-" + i);
            driver.switchTo().defaultContent();
        }

        Assert.assertTrue(driver.getCurrentUrl().contains("checkout"), "The checkout page should open");
    }
}

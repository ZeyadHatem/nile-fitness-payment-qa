package com.nilefitness.tests.j1_checkout;

import com.nilefitness.api.InquiryApi;
import com.nilefitness.flows.CheckoutFlows;
import com.nilefitness.ui.Browser;
import io.restassured.response.Response;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.List;

/**
 * J1 on the real Unified Checkout page, the way a gym member pays.
 */
public class CheckoutUiTest {

    private WebDriver driver;

    @BeforeMethod
    public void openBrowser() {
        driver = Browser.start();
    }

    @AfterMethod(alwaysRun = true)
    public void closeBrowser() {
        Browser.quit(driver);
    }

    @Test(description = "TC-J1-01 | Verify successful card payment with 3DS on the checkout page")
    public void successfulCardPayment() {
        CheckoutFlows.Result result = CheckoutFlows.payOnCheckout(driver, 50000, false);

        Assert.assertEquals(result.resultPageText, "Approved", "The member sees an approval page");
        Assert.assertTrue(result.transaction.jsonPath().getBoolean("success"));
        Assert.assertTrue(result.transaction.jsonPath().getBoolean("is_3d_secure"), "Card payments go through 3DS");
        Assert.assertEquals(result.transaction.jsonPath().getInt("amount_cents"), 50000);
    }

    @Test(description = "TC-J4-01 | Verify a card token is saved when 'save card' is ticked")
    public void cardTokenIsSavedWhenTicked() {
        CheckoutFlows.Result result = CheckoutFlows.payOnCheckout(driver, 1000, true);

        Response tokens = InquiryApi.cardTokensByOrderId(result.orderId);
        List<Object> list = tokens.jsonPath().getList("");
        Assert.assertFalse(list.isEmpty(), "A card token must exist for this order");
        Assert.assertEquals(tokens.jsonPath().getString("[0].obj.masked_pan"), "xxxx-xxxx-xxxx-2346",
                "Only the last 4 digits may be stored");
    }

    @Test(description = "TC-J4-07 | Verify no card token is saved when 'save card' is not ticked")
    public void noCardTokenWhenNotTicked() {
        CheckoutFlows.Result result = CheckoutFlows.payOnCheckout(driver, 1000, false);

        Response tokens = InquiryApi.cardTokensByOrderId(result.orderId);

        // Observed: Paymob answers 404 "No card tokens found for this order"
        Assert.assertEquals(tokens.statusCode(), 404, "No card should be saved without the member's consent");
        Assert.assertTrue(tokens.asString().contains("No card tokens found"));
    }
}

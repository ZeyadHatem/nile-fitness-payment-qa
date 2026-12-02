package com.nilefitness.tests.j5_auth_capture;

import com.nilefitness.api.IntentionApi;
import com.nilefitness.api.InquiryApi;
import com.nilefitness.api.ManagePaymentsApi;
import com.nilefitness.config.Config;
import com.nilefitness.flows.CardFlows;
import com.nilefitness.ui.Browser;
import com.nilefitness.utils.Checks;
import io.restassured.response.Response;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

/**
 * J5: The gym holds a deposit on a rented device (smart watch) and only takes money if it is damaged.
 * Paymob product: Auth / Capture.
 *
 * "Auth" only holds the amount on the card. "Capture" takes it (all or part). "Void" releases the hold.
 * Every test needs its own authorized transaction, which needs the 3DS page, so this class uses Chrome.
 */
public class AuthCaptureTest {

    private static final int HELD = 50000;   // 500 EGP
    private static final int PART = 20000;   // 200 EGP

    private WebDriver driver;

    @BeforeClass
    public void openBrowser() {
        driver = Browser.start();
    }

    @AfterClass(alwaysRun = true)
    public void closeBrowser() {
        Browser.quit(driver);
    }

    @Test(description = "TC-J5-01 | Verify an auth payment holds the amount without capturing it")
    public void authHoldsTheAmount() {
        Response auth = newAuthorizedTransaction();

        Assert.assertTrue(auth.jsonPath().getBoolean("success"));
        Assert.assertTrue(auth.jsonPath().getBoolean("is_auth"), "It must be an authorization");
        Assert.assertFalse(auth.jsonPath().getBoolean("is_capture"), "Nothing is captured yet");
    }

    @Test(description = "TC-J5-02 | Verify partial capture of 200 EGP from 500 EGP")
    public void partialCapture() {
        Object id = newAuthorizedTransaction().jsonPath().get("id");

        Response capture = ManagePaymentsApi.capture(id, PART);

        Assert.assertTrue(capture.jsonPath().getBoolean("success"));
        Assert.assertEquals(capture.jsonPath().getInt("amount_cents"), PART);
    }

    @Test(description = "TC-J5-03 | Verify capture of 50001 on a 50000 auth is rejected")
    public void captureAboveHeldAmountIsRejected() {
        Object id = newAuthorizedTransaction().jsonPath().get("id");

        Response capture = ManagePaymentsApi.capture(id, HELD + 1);

        Checks.assertMoneyActionRefused(capture, "Cannot take more than was held");
    }

    @Test(description = "TC-J5-04 | Verify capture of exactly the authorized amount succeeds")
    public void captureExactAmount() {
        Object id = newAuthorizedTransaction().jsonPath().get("id");

        Response capture = ManagePaymentsApi.capture(id, HELD);

        Assert.assertTrue(capture.jsonPath().getBoolean("success"));
    }

    @Test(description = "TC-J5-05 | Verify capture after a full capture is rejected")
    public void captureAfterFullCaptureIsRejected() {
        Object id = newAuthorizedTransaction().jsonPath().get("id");
        ManagePaymentsApi.capture(id, HELD);

        Response capture = ManagePaymentsApi.capture(id, 1);

        Checks.assertMoneyActionRefused(capture, "Nothing is left to capture");
    }

    @Test(description = "TC-J5-06 | Verify void of an uncaptured auth releases it")
    public void voidReleasesTheHold() {
        Object id = newAuthorizedTransaction().jsonPath().get("id");

        Response voided = ManagePaymentsApi.voidTransaction(id);

        Assert.assertTrue(voided.jsonPath().getBoolean("success"));
        Assert.assertTrue(InquiryApi.byTransactionId(id).jsonPath().getBoolean("is_voided"));
    }

    @Test(description = "TC-J5-07 | Verify capture after void is rejected")
    public void captureAfterVoidIsRejected() {
        Object id = newAuthorizedTransaction().jsonPath().get("id");
        ManagePaymentsApi.voidTransaction(id);

        Response capture = ManagePaymentsApi.capture(id, PART);

        Checks.assertMoneyActionRefused(capture, "A released hold cannot be captured");
    }

    @Test(description = "TC-J5-08 | Verify capture of zero is rejected")
    public void zeroCaptureIsRejected() {
        Object id = newAuthorizedTransaction().jsonPath().get("id");

        Response capture = ManagePaymentsApi.capture(id, 0);

        Checks.assertMoneyActionRefused(capture, "A zero capture makes no sense");
    }

    private Response newAuthorizedTransaction() {
        int authId = Config.authIntegrationId();
        return CardFlows.payWithTestCardAndApprove(driver, IntentionApi.validBody(HELD, authId), authId);
    }
}

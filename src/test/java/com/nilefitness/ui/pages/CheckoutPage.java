package com.nilefitness.ui.pages;

import com.nilefitness.data.TestData;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Paymob Unified Checkout page (https://eg.checkout.paymob.com).
 * The customer lands here after the gym creates an intention.
 */
public class CheckoutPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By totalAmount = By.xpath("//*[contains(text(),'EGP')]");
    private final By cardNumber = By.id("number");
    private final By expiry = By.id("expiry");
    private final By cvv = By.id("cvc");
    private final By cardholderName = By.id("name");
    private final By saveCardLabel = By.cssSelector("label[for='save_card']");
    private final By saveCardCheckbox = By.id("save_card");
    private final By payButton = By.id("pay-button");

    public CheckoutPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(30));
    }

    public CheckoutPage open(String checkoutUrl) {
        driver.get(checkoutUrl);
        wait.until(ExpectedConditions.visibilityOfElementLocated(cardNumber));
        return this;
    }

    public CheckoutPage enterTestCard() {
        type(cardNumber, TestData.TEST_CARD_NUMBER);
        type(expiry, TestData.TEST_CARD_EXPIRY_MONTH + TestData.TEST_CARD_EXPIRY_YEAR);
        type(cvv, TestData.TEST_CARD_CVV);
        type(cardholderName, TestData.TEST_CARD_NAME);
        return this;
    }

    /** Ticks "Save card for future use". The real checkbox is hidden, so we click its label. */
    public CheckoutPage tickSaveCard() {
        if (!driver.findElement(saveCardCheckbox).isSelected()) {
            driver.findElement(saveCardLabel).click();
        }
        return this;
    }

    public boolean isPayButtonEnabled() {
        return driver.findElement(payButton).isEnabled();
    }

    public void pay() {
        wait.until(ExpectedConditions.elementToBeClickable(payButton)).click();
    }

    /** True if the page shows the given amount text, for example "500.00". */
    public boolean showsAmount(String amountText) {
        for (WebElement element : driver.findElements(totalAmount)) {
            if (element.getText().contains(amountText)) {
                return true;
            }
        }
        return false;
    }

    private void type(By field, String text) {
        WebElement input = driver.findElement(field);
        input.clear();
        input.sendKeys(text);
    }
}

package com.nilefitness.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * The 3D Secure step after the customer pays with a card.
 *
 * In Test mode this step can look two ways:
 * 1. "Frictionless": the test card is approved automatically and the browser lands
 *    on a result page that says "Approved" (this is what our test account does).
 * 2. "Challenge": an ACS emulator page where you pick a result and press Submit.
 * This page object handles both, so the tests do not care which one appears.
 */
public class ThreeDsPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By submitButton = By.xpath(
            "//button[contains(translate(., 'SUBMIT', 'submit'), 'submit')] | //input[@type='submit']");
    private final By resultDropdown = By.tagName("select");
    private final By resultHeading = By.tagName("h2");

    public ThreeDsPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(45));
    }

    public ThreeDsPage open(String url) {
        driver.get(url);
        return this;
    }

    /** Passes 3DS with a successful result. Returns the text of the result page, for example "Approved". */
    public String approve() {
        return complete("Y");
    }

    private String complete(String resultCode) {
        // Wait until we see either a Submit button (challenge) or a result heading (frictionless)
        wait.until(d -> !d.findElements(submitButton).isEmpty() || hasResultHeading());

        if (!driver.findElements(submitButton).isEmpty()) {
            chooseResult(resultCode);
            driver.findElement(submitButton).click();
            wait.until(d -> hasResultHeading());
        }
        return driver.findElement(resultHeading).getText().trim();
    }

    private boolean hasResultHeading() {
        for (WebElement heading : driver.findElements(resultHeading)) {
            String text = heading.getText().trim();
            if (text.equalsIgnoreCase("Approved") || text.toLowerCase().contains("declined")) {
                return true;
            }
        }
        return false;
    }

    /** In a challenge page, pick the option that starts with the result code ("Y" = authenticated). */
    private void chooseResult(String code) {
        List<WebElement> dropdowns = driver.findElements(resultDropdown);
        if (dropdowns.isEmpty()) {
            return;
        }
        Select select = new Select(dropdowns.get(0));
        for (WebElement option : select.getOptions()) {
            if (option.getText().trim().startsWith(code)) {
                select.selectByVisibleText(option.getText());
                return;
            }
        }
    }
}

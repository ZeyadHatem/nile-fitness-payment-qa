package com.nilefitness.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * The 3D Secure page.
 * In Test mode Paymob does not show a real bank OTP page. It shows an
 * "ACS Emulator" page where you choose the authentication result and press Submit.
 * If you do not press Submit, the transaction stays "Pending 3DS Authorization".
 */
public class ThreeDsPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By submitButton = By.xpath(
            "//button[contains(translate(., 'SUBMIT', 'submit'), 'submit')] | //input[@type='submit']");
    private final By resultDropdown = By.tagName("select");

    public ThreeDsPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(30));
    }

    public ThreeDsPage open(String url) {
        driver.get(url);
        return this;
    }

    /** Chooses a successful authentication and submits the form. */
    public void approve() {
        wait.until(ExpectedConditions.presenceOfElementLocated(submitButton));
        chooseResult("Y");
        driver.findElement(submitButton).click();
        waitUntilPageLeaves();
    }

    /** Chooses a failed authentication and submits the form. */
    public void reject() {
        wait.until(ExpectedConditions.presenceOfElementLocated(submitButton));
        chooseResult("N");
        driver.findElement(submitButton).click();
        waitUntilPageLeaves();
    }

    /**
     * If the page has a dropdown of results, pick the option whose text starts with the code
     * ("Y" = authenticated, "N" = not authenticated).
     */
    private void chooseResult(String code) {
        List<WebElement> dropdowns = driver.findElements(resultDropdown);
        if (dropdowns.isEmpty()) {
            return;
        }
        Select select = new Select(dropdowns.get(0));
        for (WebElement option : select.getOptions()) {
            String text = option.getText().trim();
            if (text.startsWith(code) || text.contains("(" + code + ")")) {
                select.selectByVisibleText(option.getText());
                return;
            }
        }
    }

    private void waitUntilPageLeaves() {
        String before = driver.getCurrentUrl();
        wait.until(d -> !d.getCurrentUrl().equals(before));
    }
}

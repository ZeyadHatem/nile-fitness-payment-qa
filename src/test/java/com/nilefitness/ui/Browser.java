package com.nilefitness.ui;

import io.qameta.allure.Allure;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Opens and closes Chrome for the UI tests, and saves evidence (screenshot + page HTML).
 * Selenium Manager downloads the right ChromeDriver by itself, so no setup is needed.
 */
public class Browser {

    /**
     * Starts Chrome. On GitHub Actions it runs "headless" (no window).
     * Run with -Dheadless=false on your machine to watch it.
     */
    public static WebDriver start(int width, int height) {
        ChromeOptions options = new ChromeOptions();
        if (!"false".equals(System.getProperty("headless"))) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--window-size=" + width + "," + height);
        options.addArguments("--no-sandbox", "--disable-dev-shm-usage");
        // Keep the browser console, so failures show JavaScript and network errors
        org.openqa.selenium.logging.LoggingPreferences logs = new org.openqa.selenium.logging.LoggingPreferences();
        logs.enable(org.openqa.selenium.logging.LogType.BROWSER, java.util.logging.Level.ALL);
        options.setCapability("goog:loggingPrefs", logs);
        return new ChromeDriver(options);
    }

    public static WebDriver start() {
        return start(1366, 900);
    }

    /** Saves a screenshot and the page HTML into the Allure report and the evidence folder. */
    public static void saveEvidence(WebDriver driver, String name) {
        if (driver == null) {
            return;
        }
        try {
            byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            String html = driver.getPageSource();

            Allure.addAttachment(name + " - screenshot", "image/png", new ByteArrayInputStream(png), "png");
            Allure.addAttachment(name + " - page", "text/html", html, "html");

            StringBuilder console = new StringBuilder();
            driver.manage().logs().get(org.openqa.selenium.logging.LogType.BROWSER)
                    .forEach(entry -> console.append(entry.getLevel()).append(" ").append(entry.getMessage()).append("\n"));
            Allure.addAttachment(name + " - console", "text/plain", console.toString(), "txt");

            Path folder = Path.of("target", "evidence");
            Files.createDirectories(folder);
            Files.write(folder.resolve(name + ".png"), png);
            Files.writeString(folder.resolve(name + ".html"), html, StandardCharsets.UTF_8);
            Files.writeString(folder.resolve(name + "-console.txt"), console.toString(), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            System.out.println("Could not save evidence: " + e.getMessage());
        }
    }

    public static void quit(WebDriver driver) {
        if (driver != null) {
            driver.quit();
        }
    }
}

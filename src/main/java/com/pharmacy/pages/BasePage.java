package com.pharmacy.pages;

import com.pharmacy.ai.SelfHealingLocators;
import com.pharmacy.config.ConfigReader;
import org.openqa.selenium.Alert;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;
import java.util.function.Function;

/** Shared waiting and interaction helpers used by every page object. */
public abstract class BasePage {

    protected final Logger log = LoggerFactory.getLogger(getClass());
    protected final WebDriver driver;
    protected final WebDriverWait wait;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(ConfigReader.getInt("explicit.wait.seconds")));
        this.wait.ignoring(StaleElementReferenceException.class);
    }

    protected WebElement waitForVisible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected WebElement waitForClickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    protected List<WebElement> waitForAll(By locator) {
        return wait.until(ExpectedConditions.presenceOfAllElementsLocatedBy(locator));
    }

    protected void click(By locator) {
        log.debug("Click {}", locator);
        waitForClickable(locator).click();
    }

    protected void type(By locator, String text) {
        WebElement element = waitForVisible(locator);
        element.clear();
        element.sendKeys(text);
    }

    protected String text(By locator) {
        return waitForVisible(locator).getText().trim();
    }

    /**
     * Finds an element by its locator and, if the locator no longer matches, heals it from the
     * {@code intent} (what the element is for) using Claude, or a heuristic when offline.
     */
    protected WebElement find(By locator, String intent) {
        return waitUntil(d -> SelfHealingLocators.find(d, locator, intent));
    }

    protected void click(By locator, String intent) {
        log.debug("Click {} ({})", locator, intent);
        WebElement element = find(locator, intent);
        scrollIntoView(element);
        try {
            element.click();
        } catch (org.openqa.selenium.ElementClickInterceptedException covered) {
            // a fixed navbar or overlay sits on the element after scrolling: click it directly
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
        }
    }

    protected void type(By locator, String intent, String text) {
        WebElement element = find(locator, intent);
        element.clear();
        element.sendKeys(text);
    }

    protected <T> T waitUntil(Function<WebDriver, T> condition) {
        return wait.until(condition);
    }

    /** True if a JavaScript alert is open right now (short poll, no exception). */
    public boolean isJsAlertPresent() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(3)).until(ExpectedConditions.alertIsPresent());
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    /** Waits for a JavaScript alert, returns its text and accepts it. */
    public String acceptAlert() {
        Alert alert = wait.until(ExpectedConditions.alertIsPresent());
        String message = alert.getText().trim();
        log.info("Alert: {}", message);
        alert.accept();
        return message;
    }

    protected void scrollIntoView(WebElement element) {
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", element);
    }

    public String currentUrl() {
        return driver.getCurrentUrl();
    }
}

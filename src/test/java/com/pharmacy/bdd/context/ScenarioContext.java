package com.pharmacy.bdd.context;

import com.pharmacy.pages.PharmacyPage;
import org.openqa.selenium.WebDriver;

/**
 * State shared between step classes within one scenario. Cucumber's PicoContainer creates a fresh
 * instance per scenario and injects it into every step/hook class that declares it in its constructor.
 */
public class ScenarioContext {

    private WebDriver driver;
    private PharmacyPage app;
    private String lastError;

    public WebDriver driver() {
        return driver;
    }

    public void setDriver(WebDriver driver) {
        this.driver = driver;
    }

    public PharmacyPage app() {
        if (app == null) {
            throw new IllegalStateException("The pharmacy app has not been opened in this scenario.");
        }
        return app;
    }

    public void setApp(PharmacyPage app) {
        this.app = app;
    }

    public String lastError() {
        return lastError;
    }

    public void setLastError(String lastError) {
        this.lastError = lastError;
    }
}

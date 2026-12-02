package com.pharmacy.bdd.hooks;

import com.pharmacy.ai.AiAssistant;
import com.pharmacy.ai.FailureTriage;
import com.pharmacy.ai.SelfHealingLocators;
import com.pharmacy.bdd.context.ScenarioContext;
import com.pharmacy.driver.DriverFactory;
import io.cucumber.java.After;
import io.cucumber.java.AfterStep;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Every scenario gets a brand-new browser. Every scenario's report carries the self-healing log
 * (if any locator was healed) and the AI usage line; failed scenarios also get a screenshot and
 * a failure triage written by Claude (or an offline summary).
 */
public class Hooks {

    private static final Logger LOG = LoggerFactory.getLogger(Hooks.class);
    private final ScenarioContext context;

    public Hooks(ScenarioContext context) {
        this.context = context;
    }

    @Before
    public void startBrowser(Scenario scenario) {
        LOG.info("Starting scenario: {}", scenario.getName());
        SelfHealingLocators.reset();
        DriverFactory.initDriver();
        context.setDriver(DriverFactory.getDriver());
    }

    /** Remembers the first failing step so the triage can quote it. */
    @AfterStep
    public void rememberError(Scenario scenario) {
        if (scenario.isFailed() && context.lastError() == null) {
            context.setLastError(scenario.getStatus() + " at a step of scenario \"" + scenario.getName() + "\"");
        }
    }

    @After
    public void stopBrowser(Scenario scenario) {
        if (!SelfHealingLocators.events().isEmpty()) {
            StringBuilder log = new StringBuilder("Self-healed locators in this scenario:\n");
            SelfHealingLocators.events().forEach(e -> log.append("- ").append(e.describe()).append('\n'));
            scenario.attach(log.toString(), "text/plain", "Self-healing log");
        }
        if (scenario.isFailed() && DriverFactory.hasDriver()) {
            byte[] png = ((TakesScreenshot) DriverFactory.getDriver()).getScreenshotAs(OutputType.BYTES);
            scenario.attach(png, "image/png", "Failure screenshot");
            String error = context.lastError() == null ? "(see step output)" : context.lastError();
            scenario.attach(FailureTriage.diagnose(scenario.getName(), error, DriverFactory.getDriver()),
                    "text/markdown", "Failure triage");
        }
        scenario.log(AiAssistant.get().usageSummary());
        DriverFactory.quitDriver();
        LOG.info("Finished scenario: {} -> {}", scenario.getName(), scenario.getStatus());
    }
}

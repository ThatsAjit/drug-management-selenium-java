package com.pharmacy.bdd.runners;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.testng.annotations.DataProvider;

/**
 * Cucumber entry point, executed by TestNG through Surefire.
 * Filter scenarios with -Dcucumber.filter.tags="@booking".
 */
@CucumberOptions(
        features = "src/test/resources/features",
        glue = {"com.pharmacy.bdd.hooks", "com.pharmacy.bdd.steps"},
        plugin = {
                "pretty",
                "summary",
                "html:target/cucumber-reports/cucumber.html",
                "json:target/cucumber-reports/cucumber.json"
        },
        monochrome = true)
public class TestRunner extends AbstractTestNGCucumberTests {

    /** Set parallel = true to run scenarios in parallel; DriverFactory is already thread-safe. */
    @Override
    @DataProvider(parallel = false)
    public Object[][] scenarios() {
        return super.scenarios();
    }
}

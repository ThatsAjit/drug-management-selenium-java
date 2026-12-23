package com.pharmacy.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.Select;

/** The inventory tab's totals, the dispense form's stock hint, the log's empty notice and the reset button. */
public class Dashboard extends BasePage {

    private static final By STAT_DRUGS = By.id("stat-drugs");
    private static final By STAT_UNITS = By.id("stat-units");
    private static final By STAT_VALUE = By.id("stat-value");
    private static final By DISPENSE_TAB = By.id("tab-dispense");
    private static final By DISPENSE_DRUG = By.id("dispense-drug");
    private static final By STOCK_HINT = By.id("dispense-stock-hint");
    private static final By LOG_EMPTY = By.id("log-empty");
    private static final By RESET = By.id("reset");
    private static final By INVENTORY_TAB = By.id("tab-inventory");

    public Dashboard(WebDriver driver) {
        super(driver);
    }

    /** The totals sit on the inventory tab, so it is opened before they are read. */
    public Dashboard openSummary() {
        click(INVENTORY_TAB);
        waitForVisible(STAT_DRUGS);
        return this;
    }

    public String drugs() {
        return text(STAT_DRUGS);
    }

    public String units() {
        return text(STAT_UNITS);
    }

    public String stockValue() {
        return text(STAT_VALUE);
    }

    /** Opens the dispense tab and selects the first drug whose option starts with the given name. */
    public Dashboard pickForDispense(String drug) {
        click(DISPENSE_TAB);
        Select select = new Select(waitForVisible(DISPENSE_DRUG));
        select.getOptions().stream().filter(o -> o.getText().startsWith(drug)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No dispense option starting with " + drug)).click();
        return this;
    }

    public String stockHint() {
        return text(STOCK_HINT);
    }

    public String logNotice() {
        return text(LOG_EMPTY);
    }

    /** Clicks the reset button and returns to the inventory tab, where the reset message is shown. */
    public Dashboard resetDemoData() {
        click(RESET);
        click(INVENTORY_TAB);
        return this;
    }
}

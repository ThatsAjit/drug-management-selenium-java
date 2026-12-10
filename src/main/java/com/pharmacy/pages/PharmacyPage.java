package com.pharmacy.pages;

import com.pharmacy.config.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.List;
import java.util.Map;

/**
 * MedStock Pharmacy demo (https://thatsajit.github.io/demo/pharmacy/): inventory table with search and
 * filters, the add-drug form, the dispense form, the alerts lists and the dispense log. One page object,
 * because the app is a single page with tabs.
 */
public class PharmacyPage extends BasePage {

    private static final By TAB_INVENTORY = By.id("tab-inventory");
    private static final By TAB_DISPENSE = By.id("tab-dispense");
    private static final By TAB_ALERTS = By.id("tab-alerts");
    private static final By TAB_LOG = By.id("tab-log");
    private static final By ALERT_COUNT = By.id("alert-count");
    private static final By RESET = By.id("reset");

    private static final By SEARCH = By.id("search");
    private static final By FILTER_FORM = By.id("filter-form");
    private static final By FILTER_RX = By.id("filter-rx");
    private static final By DRUG_ROWS = By.cssSelector("#drug-rows tr:not(.empty)");
    private static final By STAT_DRUGS = By.id("stat-drugs");

    private static final By ADD_NAME = By.id("add-name");
    private static final By ADD_STRENGTH = By.id("add-strength");
    private static final By ADD_FORM = By.id("add-form-type");
    private static final By ADD_STOCK = By.id("add-stock");
    private static final By ADD_REORDER = By.id("add-reorder");
    private static final By ADD_EXPIRY = By.id("add-expiry");
    private static final By ADD_PRICE = By.id("add-price");
    private static final By ADD_RX = By.id("add-rx");
    private static final By ADD_SUBMIT = By.id("add-submit");
    private static final By ADD_MESSAGE = By.cssSelector("#add-message .alert");

    private static final By DISPENSE_DRUG = By.id("dispense-drug");
    private static final By DISPENSE_QTY = By.id("dispense-qty");
    private static final By DISPENSE_PATIENT = By.id("dispense-patient");
    private static final By DISPENSE_RX = By.id("dispense-rx");
    private static final By DISPENSE_SUBMIT = By.id("dispense-submit");
    private static final By DISPENSE_MESSAGE = By.cssSelector("#dispense-message .alert");

    private static final By LOW_ROWS = By.cssSelector("#low-rows tr:not(.empty)");
    private static final By EXP_ROWS = By.cssSelector("#exp-rows tr:not(.empty)");
    private static final By LOG_ROWS = By.cssSelector("#log-rows tr");

    // Locators from an older build of the app that no longer match: used to demonstrate self-healing.
    private static final By LEGACY_SEARCH = By.id("inventory-search-legacy");
    private static final By LEGACY_ADD_NAME = By.id("drug-name-legacy");
    private static final By LEGACY_ADD_SUBMIT = By.cssSelector("button#add-drug-legacy");

    public PharmacyPage(WebDriver driver) {
        super(driver);
    }

    /** Opens the app with its demo data reset, so every scenario starts from the same inventory. */
    public PharmacyPage open() {
        driver.get(ConfigReader.baseUrl() + "?reset=1");
        waitForAll(DRUG_ROWS);
        return this;
    }

    public PharmacyPage openInventoryTab() { click(TAB_INVENTORY); return this; }
    public PharmacyPage openDispenseTab() { click(TAB_DISPENSE); waitForVisible(DISPENSE_DRUG); return this; }
    public PharmacyPage openAlertsTab() { click(TAB_ALERTS); return this; }
    public PharmacyPage openLogTab() { click(TAB_LOG); return this; }

    // ---- inventory ----
    public PharmacyPage search(String text) { type(SEARCH, text); return this; }
    public PharmacyPage filterForm(String form) { new org.openqa.selenium.support.ui.Select(waitForVisible(FILTER_FORM)).selectByVisibleText(form); return this; }
    public PharmacyPage filterPrescriptionOnly(boolean on) { WebElement cb = waitForVisible(FILTER_RX); if (cb.isSelected() != on) { cb.click(); } return this; }
    public List<WebElement> drugRows() { return driver.findElements(DRUG_ROWS); }
    public int drugRowCount() { return drugRows().size(); }
    public List<String> drugNames() { return drugRows().stream().map(r -> r.findElement(By.cssSelector(".name")).getText().trim()).toList(); }
    public int statDrugs() { return Integer.parseInt(text(STAT_DRUGS)); }

    public String stockOf(String drugName) {
        return driver.findElement(By.cssSelector("#drug-rows tr[data-name='" + drugName + "'] .stock")).getText().trim();
    }

    public List<String> flagsOf(String drugName) {
        return driver.findElements(By.cssSelector("#drug-rows tr[data-name='" + drugName + "'] .flags .badge")).stream().map(WebElement::getText).toList();
    }

    /** Keys: name, strength, form, stock, reorder, expiry (yyyy-MM-dd), price, rx (true/false). Only the keys present are set. */
    public PharmacyPage fillAddForm(Map<String, String> form) {
        if (form.containsKey("name")) { type(ADD_NAME, form.get("name")); }
        if (form.containsKey("strength")) { type(ADD_STRENGTH, form.get("strength")); }
        if (form.containsKey("form")) { new org.openqa.selenium.support.ui.Select(waitForVisible(ADD_FORM)).selectByVisibleText(form.get("form")); }
        if (form.containsKey("stock")) { type(ADD_STOCK, form.get("stock")); }
        if (form.containsKey("reorder")) { type(ADD_REORDER, form.get("reorder")); }
        if (form.containsKey("expiry")) { setDateInput(ADD_EXPIRY, form.get("expiry")); }
        if (form.containsKey("price")) { type(ADD_PRICE, form.get("price")); }
        if (form.containsKey("rx")) { WebElement cb = waitForVisible(ADD_RX); if (cb.isSelected() != Boolean.parseBoolean(form.get("rx"))) { cb.click(); } }
        return this;
    }

    public PharmacyPage submitAddForm() { click(ADD_SUBMIT); return this; }
    public String addMessage() { return text(ADD_MESSAGE); }

    // ---- dispense ----
    /** Keys: drug (option text prefix, e.g. "Paracetamol"), quantity, patient, prescription. */
    public PharmacyPage fillDispenseForm(Map<String, String> form) {
        if (form.containsKey("drug")) {
            org.openqa.selenium.support.ui.Select select = new org.openqa.selenium.support.ui.Select(waitForVisible(DISPENSE_DRUG));
            select.getOptions().stream().filter(o -> o.getText().startsWith(form.get("drug"))).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("No drug option starting with " + form.get("drug"))).click();
        }
        if (form.containsKey("quantity")) { type(DISPENSE_QTY, form.get("quantity")); }
        if (form.containsKey("patient")) { type(DISPENSE_PATIENT, form.get("patient")); }
        if (form.containsKey("prescription")) { type(DISPENSE_RX, form.get("prescription")); }
        return this;
    }

    public PharmacyPage submitDispense() { click(DISPENSE_SUBMIT); return this; }
    public String dispenseMessage() { return text(DISPENSE_MESSAGE); }

    // ---- alerts and log ----
    public List<String> lowStockNames() { return driver.findElements(LOW_ROWS).stream().map(r -> r.getAttribute("data-name")).toList(); }
    public List<String> expiringNames() { return driver.findElements(EXP_ROWS).stream().map(r -> r.getAttribute("data-name")).toList(); }
    public int alertCount() { return Integer.parseInt(text(ALERT_COUNT)); }
    public int logRowCount() { return driver.findElements(LOG_ROWS).size(); }
    public String firstLogRow() { return driver.findElements(LOG_ROWS).isEmpty() ? "" : driver.findElements(LOG_ROWS).get(0).getText(); }

    // ---- restock and reorder suggestions ----
    private static final By TAB_RESTOCK = By.id("tab-restock");
    private static final By RESTOCK_DRUG = By.id("restock-drug");
    private static final By RESTOCK_QTY = By.id("restock-qty");
    private static final By RESTOCK_EXPIRY = By.id("restock-expiry");
    private static final By RESTOCK_SUPPLIER = By.id("restock-supplier");
    private static final By RESTOCK_SUBMIT = By.id("restock-submit");
    private static final By RESTOCK_MESSAGE = By.cssSelector("#restock-message .alert");
    private static final By RESTOCK_ROWS = By.cssSelector("#restock-rows tr");
    private static final By REORDER_ROWS = By.cssSelector("#reorder-rows tr:not(.empty)");

    public PharmacyPage openRestockTab() { click(TAB_RESTOCK); waitForVisible(RESTOCK_DRUG); return this; }

    /** Keys: drug (option text prefix), quantity, expiry (yyyy-MM-dd), supplier. */
    public PharmacyPage fillRestockForm(Map<String, String> form) {
        if (form.containsKey("drug")) {
            org.openqa.selenium.support.ui.Select select = new org.openqa.selenium.support.ui.Select(waitForVisible(RESTOCK_DRUG));
            select.getOptions().stream().filter(o -> o.getText().startsWith(form.get("drug"))).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("No drug option starting with " + form.get("drug"))).click();
        }
        if (form.containsKey("quantity")) { type(RESTOCK_QTY, form.get("quantity")); }
        if (form.containsKey("expiry")) { setDateInput(RESTOCK_EXPIRY, form.get("expiry")); }
        if (form.containsKey("supplier")) { type(RESTOCK_SUPPLIER, form.get("supplier")); }
        return this;
    }

    public PharmacyPage submitRestock() { click(RESTOCK_SUBMIT); return this; }
    public String restockMessage() { return text(RESTOCK_MESSAGE); }
    public int restockLogCount() { return driver.findElements(RESTOCK_ROWS).size(); }
    public String firstRestockRow() { return driver.findElements(RESTOCK_ROWS).isEmpty() ? "" : driver.findElements(RESTOCK_ROWS).get(0).getText(); }

    /** Drug name to suggested order quantity, from the Alerts tab. */
    public Map<String, String> reorderSuggestions() {
        Map<String, String> out = new java.util.LinkedHashMap<>();
        for (WebElement row : driver.findElements(REORDER_ROWS)) {
            out.put(row.getAttribute("data-name"), row.findElement(By.cssSelector(".suggested")).getText().trim());
        }
        return out;
    }

    // ---- self-healing demonstrations ----
    public PharmacyPage searchWithLegacyLocator(String text) {
        type(LEGACY_SEARCH, "Search field of the inventory (placeholder \"name or form\")", text);
        return this;
    }

    public PharmacyPage typeDrugNameWithLegacyLocator(String name) {
        type(LEGACY_ADD_NAME, "Name field of the add-drug form", name);
        return this;
    }

    public PharmacyPage submitAddFormWithLegacyLocator() {
        click(LEGACY_ADD_SUBMIT, "\"Add drug\" button");
        return this;
    }

    private void setDateInput(By locator, String isoDate) {
        WebElement input = waitForVisible(locator);
        ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("arguments[0].value = arguments[1]; arguments[0].dispatchEvent(new Event('input', {bubbles: true}));", input, isoDate);
    }
}

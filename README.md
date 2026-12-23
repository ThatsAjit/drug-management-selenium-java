# Drug Management UI Automation (Selenium + Java, Cucumber BDD, AI-assisted)

[![UI tests](https://github.com/ThatsAjit/drug-management-selenium-java/actions/workflows/ui-tests.yml/badge.svg)](https://github.com/ThatsAjit/drug-management-selenium-java/actions/workflows/ui-tests.yml)

Selenium 4 / Cucumber-JVM 7 / TestNG framework (Java 17, Page Object Model) for a pharmacy inventory application: the **MedStock
Pharmacy** demo at https://thatsajit.github.io/demo/pharmacy/ (a static app published with this portfolio;
its data lives in the browser and every scenario opens it with `?reset=1`, so runs are independent and
deterministic). Covers the inventory table with search and filters, adding drugs with validation,
dispensing against stock and prescriptions, receiving stock with reorder suggestions, the dispense and
restock logs, and low-stock / expiry alerts.

The framework carries the same AI layer as [ai-assisted-selenium-java](https://github.com/ThatsAjit/ai-assisted-selenium-java),
built on the Anthropic Java SDK: self-healing locators (a broken locator plus the element's intent and
the live DOM go to Claude, the proposal is verified, cached and logged in the Cucumber report), failure
triage attached to the failure screenshot, and a scenario drafter that writes Gherkin from a plain-English
requirement using only existing steps. Without an `ANTHROPIC_API_KEY` it runs offline with heuristic
fallbacks, so CI stays green.

Scenarios are written in Gherkin under `src/test/resources/features`. Step definitions drive one page
object (`PharmacyPage`, the app is a single page with tabs) and share a per-scenario `ScenarioContext`
through PicoContainer. Failed scenarios keep a screenshot and a triage note in the report.

Matching frameworks for the drug-management domain: `drug-management-playwright-dotnet` and `drug-management-restassured-java`.

## Features and scenarios (29)

| Feature (tag) | Scenario |
|---|---|
| inventory (`@inventory`) | The inventory lists the seeded drugs |
| inventory | Searching by name filters the table |
| inventory | Filtering by dosage form shows only that form |
| inventory | The prescription-only filter hides over-the-counter drugs |
| inventory | Low stock and expiring drugs are flagged in the table |
| inventory | Adding a drug with valid details puts it in the inventory |
| inventory | Adding a drug without a name or expiry is rejected |
| inventory | A duplicate drug and strength is rejected |
| dispense (`@dispense`) | Dispensing an over-the-counter drug reduces its stock and is logged |
| dispense | A prescription drug cannot be dispensed without a prescription number |
| dispense | A prescription drug is dispensed with a prescription number |
| dispense | Dispensing more than the available stock is refused |
| dispense | Dispensing without a patient name is refused |
| restock (`@restock`) | Receiving stock takes a drug off the low-stock list and is logged |
| restock | Receiving stock with a new expiry clears the expiring flag |
| restock | Receiving zero quantity is refused |
| restock | Reorder suggestions cover every low-stock drug |
| alerts (`@alerts`) | Low stock and expiring drugs are listed with a badge count |
| alerts | Dispensing a drug below its reorder level adds it to the low stock list |
| ai-assisted (`@ai`) | A search field whose locator no longer matches is healed and the filter still works |
| ai-assisted | Two broken locators on the add-drug form are healed and the drug is added |
| ai-assisted | A healed locator is cached and reused instead of being healed again |
| dashboard (`@dashboard`) | The inventory summary totals the seeded stock |
| dashboard | Dispensing lowers the units and the stock value |
| dashboard | Adding a drug raises every total |
| dashboard | The dispense form hints the stock and whether a prescription is needed |
| dashboard | A fresh log says nothing has been dispensed |
| dashboard | Resetting the demo data restores the seeded stock |
| dashboard | A past expiry and a negative price are both rejected |

The `@ai` scenarios drive `PharmacyPage` through locators that are broken on purpose (`#inventory-search-legacy`, `#drug-name-legacy`, `button#add-drug-legacy`) and
assert on the heal log and cache.

## Running

Requirements: JDK 17+, Maven 3.9, Chrome.

```powershell
mvn test
```

By tag, with Claude, or drafting a scenario:

```powershell
mvn test "-Dcucumber.filter.tags=@dispense"
$env:ANTHROPIC_API_KEY = "<your key>"; mvn test "-Dcucumber.filter.tags=@ai"
mvn -q compile exec:java "-Dai.requirement=A pharmacist receives 20 units of Azithromycin and it leaves the low stock list"
```

| Setting | Property / env var | Default |
|---|---|---|
| Base URL, browser, headless | `base.url`, `browser`, `headless` (`config.properties`, `-D` or env) | demo URL, chrome, true |
| AI on/off, model, effort | `ai.enabled`, `ai.model`, `ai.effort` | true, `claude-opus-5-5`, low |
| DOM size sent | `ai.dom.max.chars` | 20000 |

Reports: `target/cucumber-reports/cucumber.html` (heal log, triage and AI usage per scenario),
`target/ai/heals.json` (every healed locator of the run, to fix in the page object).

## Continuous integration

`.github/workflows/ui-tests.yml` runs the suite on every push, passing the `ANTHROPIC_API_KEY` secret
when configured, and uploads the reports and `heals.json`.

## Layout

```
src/main/java/com/pharmacy/
  ai/                            AiAssistant, SelfHealingLocators, FailureTriage, ScenarioDrafter, DomSnapshot
  config/ConfigReader.java       properties, -D and env overrides
  driver/DriverFactory.java      Chrome / Edge / Firefox, headless
  pages/BasePage.java            waits, find/click/type with intent (self-healing opt-in)
  pages/PharmacyPage.java      inventory, add-drug, dispense, restock, alerts, log
src/test/java/com/pharmacy/bdd/
  hooks/Hooks.java               driver lifecycle, heal log, screenshot + triage on failure
  steps/                         PharmacySteps, RestockSteps, AiSteps
  context/ScenarioContext.java   page object shared across steps
  runners/TestRunner.java        TestNG + Cucumber runner
src/test/resources/features/     inventory, dispense, restock, alerts, ai-assisted
```

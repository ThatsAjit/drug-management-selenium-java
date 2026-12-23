package com.pharmacy.bdd.steps;

import com.pharmacy.bdd.context.ScenarioContext;
import com.pharmacy.pages.Dashboard;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.List;

import static org.testng.Assert.assertEquals;

/** Inventory totals, the dispense stock hint, the empty-log notice and resetting the demo data. */
public class DashboardSteps {

    private final ScenarioContext ctx;

    public DashboardSteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    private Dashboard dashboard() {
        return new Dashboard(ctx.driver());
    }

    @When("I pick {string} on the dispense form")
    public void iPickOnTheDispenseForm(String drug) {
        dashboard().pickForDispense(drug);
    }

    @When("I reset the demo data")
    public void iResetTheDemoData() {
        dashboard().resetDemoData();
    }

    @Then("the inventory summary shows {int} drugs, {int} units and a stock value of {string}")
    public void theInventorySummaryShows(int drugs, int units, String value) {
        Dashboard d = dashboard().openSummary();
        assertEquals(List.of(d.drugs(), d.units(), d.stockValue()),
                List.of(String.valueOf(drugs), String.valueOf(units), value), "Summary drugs, units, value");
    }

    @Then("the stock hint reads {string}")
    public void theStockHintReads(String hint) {
        assertEquals(dashboard().stockHint(), hint, "Stock hint");
    }

    @Then("the log notice reads {string}")
    public void theLogNoticeReads(String notice) {
        assertEquals(dashboard().logNotice(), notice, "Log notice");
    }
}

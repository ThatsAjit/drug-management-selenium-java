package com.pharmacy.bdd.steps;

import com.pharmacy.bdd.context.ScenarioContext;
import com.pharmacy.pages.PharmacyPage;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

public class PharmacySteps {

    private final ScenarioContext ctx;

    public PharmacySteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    @Given("I open the pharmacy app")
    public void iOpenThePharmacyApp() {
        ctx.setApp(new PharmacyPage(ctx.driver()).open());
    }

    @When("I search the inventory for {string}")
    public void iSearchTheInventoryFor(String text) {
        ctx.app().search(text);
    }

    @When("I filter the inventory by form {string}")
    public void iFilterTheInventoryByForm(String form) {
        ctx.app().filterForm(form);
    }

    @When("I show prescription-only drugs")
    public void iShowPrescriptionOnlyDrugs() {
        ctx.app().filterPrescriptionOnly(true);
    }

    @When("I add a drug with:")
    public void iAddADrugWith(Map<String, String> form) {
        ctx.app().fillAddForm(form).submitAddForm();
    }

    @When("I fill the add-drug form with:")
    public void iFillTheAddDrugFormWith(Map<String, String> form) {
        ctx.app().fillAddForm(form);
    }

    @When("I dispense:")
    public void iDispense(Map<String, String> form) {
        ctx.app().openDispenseTab().fillDispenseForm(form).submitDispense();
    }

    @When("I open the alerts tab")
    public void iOpenTheAlertsTab() {
        ctx.app().openAlertsTab();
    }

    @When("I open the dispense log")
    public void iOpenTheDispenseLog() {
        ctx.app().openLogTab();
    }

    @When("I go back to the inventory")
    public void iGoBackToTheInventory() {
        ctx.app().openInventoryTab();
    }

    @Then("{int} drug(s) is/are listed")
    public void drugsAreListed(int expected) {
        assertEquals(ctx.app().drugRowCount(), expected, "Rows: " + ctx.app().drugNames());
    }

    @Then("the listed drugs are:")
    public void theListedDrugsAre(List<String> expected) {
        assertEquals(ctx.app().drugNames(), expected);
    }

    @Then("the inventory counts {int} drugs")
    public void theInventoryCountsDrugs(int expected) {
        assertEquals(ctx.app().statDrugs(), expected);
    }

    @Then("the stock of {string} is {int}")
    public void theStockOfIs(String drug, int expected) {
        ctx.app().openInventoryTab();
        assertEquals(ctx.app().stockOf(drug), String.valueOf(expected));
    }

    @Then("{string} is flagged {string}")
    public void isFlagged(String drug, String flag) {
        ctx.app().openInventoryTab();
        assertTrue(ctx.app().flagsOf(drug).contains(flag), drug + " flags: " + ctx.app().flagsOf(drug));
    }

    @Then("the add-drug message is {string}")
    public void theAddDrugMessageIs(String expected) {
        assertEquals(ctx.app().addMessage(), expected);
    }

    @Then("the add-drug message contains:")
    public void theAddDrugMessageContains(List<String> parts) {
        String message = ctx.app().addMessage();
        for (String p : parts) {
            assertTrue(message.contains(p), "'" + p + "' in: " + message);
        }
    }

    @Then("the dispense message is {string}")
    public void theDispenseMessageIs(String expected) {
        assertEquals(ctx.app().dispenseMessage(), expected);
    }

    @Then("the dispense message contains {string}")
    public void theDispenseMessageContains(String part) {
        assertTrue(ctx.app().dispenseMessage().contains(part), ctx.app().dispenseMessage());
    }

    @Then("the low stock list is:")
    public void theLowStockListIs(List<String> expected) {
        assertEquals(ctx.app().lowStockNames(), expected);
    }

    @Then("the expiring list is:")
    public void theExpiringListIs(List<String> expected) {
        assertEquals(ctx.app().expiringNames(), expected);
    }

    @Then("the alert badge shows {int}")
    public void theAlertBadgeShows(int expected) {
        assertEquals(ctx.app().alertCount(), expected);
    }

    @Then("the dispense log has {int} entry/entries")
    public void theDispenseLogHasEntries(int expected) {
        assertEquals(ctx.app().logRowCount(), expected);
    }

    @Then("the latest log entry mentions {string}")
    public void theLatestLogEntryMentions(String text) {
        assertTrue(ctx.app().firstLogRow().contains(text), ctx.app().firstLogRow());
    }
}

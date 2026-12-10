package com.pharmacy.bdd.steps;

import com.pharmacy.bdd.context.ScenarioContext;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

public class RestockSteps {

    private final ScenarioContext ctx;

    public RestockSteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    @When("I receive stock:")
    public void iReceiveStock(Map<String, String> form) {
        ctx.app().openRestockTab().fillRestockForm(form).submitRestock();
    }

    @Then("the restock message is {string}")
    public void theRestockMessageIs(String expected) {
        assertEquals(ctx.app().restockMessage(), expected);
    }

    @Then("the restock log has {int} entry/entries")
    public void theRestockLogHasEntries(int expected) {
        assertEquals(ctx.app().restockLogCount(), expected);
    }

    @Then("the latest restock entry mentions {string}")
    public void theLatestRestockEntryMentions(String text) {
        assertTrue(ctx.app().firstRestockRow().contains(text), ctx.app().firstRestockRow());
    }

    @Then("the reorder suggestions are:")
    public void theReorderSuggestionsAre(Map<String, String> expected) {
        ctx.app().openAlertsTab();
        assertEquals(ctx.app().reorderSuggestions(), expected);
    }
}

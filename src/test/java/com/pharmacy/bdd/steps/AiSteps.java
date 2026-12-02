package com.pharmacy.bdd.steps;

import com.pharmacy.ai.AiAssistant;
import com.pharmacy.ai.SelfHealingLocators;
import com.pharmacy.bdd.context.ScenarioContext;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/** Steps that exercise the AI-assisted parts of the framework through locators that are broken on purpose. */
public class AiSteps {

    private final ScenarioContext ctx;

    public AiSteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    @When("I search the inventory for {string} through the legacy locator")
    public void iSearchTheInventoryThroughTheLegacyLocator(String text) {
        ctx.app().searchWithLegacyLocator(text);
    }

    @When("I type the drug name {string} through the legacy locator")
    public void iTypeTheDrugNameThroughTheLegacyLocator(String name) {
        ctx.app().typeDrugNameWithLegacyLocator(name);
    }

    @When("I submit the add-drug form through the legacy locator")
    public void iSubmitTheAddDrugFormThroughTheLegacyLocator() {
        ctx.app().submitAddFormWithLegacyLocator();
    }

    @Then("{int} locator(s) was/were healed in this scenario")
    public void locatorsWereHealedInThisScenario(int expected) {
        List<SelfHealingLocators.HealEvent> events = SelfHealingLocators.events();
        assertEquals(events.size(), expected, "Healed locators: " + events);
    }

    @Then("at most {int} locator(s) was/were healed in this scenario")
    public void atMostLocatorsWereHealedInThisScenario(int max) {
        assertTrue(SelfHealingLocators.events().size() <= max, "Healed locators: " + SelfHealingLocators.events());
    }

    @Then("the heal cache holds a replacement for {string}")
    public void theHealCacheHoldsAReplacementFor(String originalLocator) {
        assertTrue(SelfHealingLocators.isHealed(originalLocator), "Cached replacement for " + originalLocator);
    }

    @Then("the healed locator for {string} was decided by Claude or the heuristic")
    public void theHealedLocatorWasDecidedByClaudeOrTheHeuristic(String intent) {
        SelfHealingLocators.HealEvent event = SelfHealingLocators.events().stream()
                .filter(e -> e.intent().equals(intent)).findFirst()
                .orElseThrow(() -> new AssertionError("No heal recorded for intent: " + intent));
        assertEquals(event.source(), AiAssistant.get().isOnline() ? "claude" : "heuristic", event.describe());
        assertTrue(!event.healed().equals(event.original()), "Healed locator differs from the original");
    }
}

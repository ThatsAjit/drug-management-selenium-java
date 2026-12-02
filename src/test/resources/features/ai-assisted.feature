@ai
Feature: AI-assisted execution
  As an automation engineer
  I want broken locators repaired at run time and failures explained
  So that UI drift costs less maintenance

  Background:
    Given I open the pharmacy app

  Scenario: A search field whose locator no longer matches is healed and the filter still works
    When I search the inventory for "amox" through the legacy locator
    Then the listed drugs are:
      | Amoxicillin |
    And 1 locator was healed in this scenario
    And the healed locator for "Search field of the inventory (placeholder \"name or form\")" was decided by Claude or the heuristic

  Scenario: Two broken locators on the add-drug form are healed and the drug is added
    When I fill the add-drug form with:
      | strength | 10 mg      |
      | expiry   | 2028-12-31 |
    And I type the drug name "Loratadine" through the legacy locator
    And I submit the add-drug form through the legacy locator
    Then the add-drug message is "Loratadine added to inventory."
    And 2 locators were healed in this scenario

  Scenario: A healed locator is cached and reused instead of being healed again
    When I search the inventory for "para" through the legacy locator
    And I search the inventory for "paracet" through the legacy locator
    Then at most 1 locator was healed in this scenario
    And the heal cache holds a replacement for "By.id: inventory-search-legacy"

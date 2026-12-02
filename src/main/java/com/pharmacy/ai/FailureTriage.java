package com.pharmacy.ai;

import org.openqa.selenium.WebDriver;

/**
 * Produces a short diagnosis of a failed scenario for the Cucumber report: what the test expected,
 * what the page actually showed, the most likely cause and a suggested next step. With Claude online
 * the diagnosis is written by the model from the error, the URL, the page text and a DOM excerpt;
 * offline it is a plain structured summary of the same facts.
 */
public final class FailureTriage {

    private FailureTriage() {
    }

    public static String diagnose(String scenarioName, String error, WebDriver driver) {
        String url = safe(() -> driver.getCurrentUrl());
        String title = safe(() -> driver.getTitle());
        String pageText = safe(() -> DomSnapshot.visibleText(driver));
        AiAssistant ai = AiAssistant.get();

        if (ai.isOnline()) {
            String system = """
                    You are a senior test automation engineer triaging a failed Selenium Cucumber scenario.
                    Reply in Markdown with exactly these headings: Summary, Likely cause, Evidence, Suggested fix.
                    Be concrete and brief (under 150 words). Say whether this looks like an application defect,
                    a test/locator problem, test data, or an environment/timing issue.""";
            String user = "Scenario: " + scenarioName + "\nError: " + error + "\nURL: " + url + "\nTitle: " + title
                    + "\nVisible page text: " + pageText + "\nDOM excerpt: " + safe(() -> DomSnapshot.capture(driver));
            String reply = ai.ask(system, user, 1024).orElse(null);
            if (reply != null) {
                return "### AI failure triage (Claude)\n" + reply;
            }
        }
        return "### Failure triage (offline summary)\n"
                + "- Scenario: " + scenarioName + "\n"
                + "- Error: " + firstLine(error) + "\n"
                + "- URL: " + url + "\n"
                + "- Page title: " + title + "\n"
                + "- Visible text (start): " + (pageText.length() > 300 ? pageText.substring(0, 300) + "..." : pageText) + "\n"
                + "- Set ANTHROPIC_API_KEY to get a model-written diagnosis here.";
    }

    private static String firstLine(String s) {
        if (s == null) {
            return "";
        }
        int nl = s.indexOf('\n');
        return nl > 0 ? s.substring(0, nl) : s;
    }

    private interface Supplier {
        String get();
    }

    private static String safe(Supplier s) {
        try {
            String v = s.get();
            return v == null ? "" : v;
        } catch (RuntimeException e) {
            return "";
        }
    }
}

package com.pharmacy.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pharmacy.config.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds elements by their page-object locator and, when the locator no longer matches anything,
 * asks Claude for a replacement based on the live DOM and the <i>intent</i> of the element
 * ("Book now link of a room card"). A healed locator is verified against the page, cached for the
 * rest of the run (and in {@code target/ai/heals.json} for review), and recorded so the Cucumber
 * report shows every heal.
 *
 * <p>Offline (no API key) the same intent is turned into a few conventional XPath / CSS candidates
 * (exact visible text, partial id / name, aria-label, placeholder), so the suite still passes.
 */
public final class SelfHealingLocators {

    private static final Logger LOG = LoggerFactory.getLogger(SelfHealingLocators.class);
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Map<String, By> CACHE = Collections.synchronizedMap(new LinkedHashMap<>());
    private static final ThreadLocal<List<HealEvent>> EVENTS = ThreadLocal.withInitial(ArrayList::new);

    /** One healed locator: what was asked for, what replaced it, and who decided. */
    public record HealEvent(String intent, String original, String healed, String source, String reason) {
        public String describe() {
            return String.format("[%s] \"%s\": %s  ->  %s (%s)", source, intent, original, healed, reason);
        }
    }

    private SelfHealingLocators() {
    }

    /** Heal events recorded by the current scenario's thread; cleared by {@link #reset()}. */
    public static List<HealEvent> events() {
        return Collections.unmodifiableList(EVENTS.get());
    }

    public static void reset() {
        EVENTS.get().clear();
    }

    /** True when a replacement for this original locator (its {@code toString()}) is cached for the run. */
    public static boolean isHealed(String originalLocator) {
        return CACHE.containsKey(originalLocator);
    }

    /** The locator currently used for a page-object locator (the original, or its healed replacement). */
    public static By resolve(By original) {
        return CACHE.getOrDefault(original.toString(), original);
    }

    /**
     * Returns the first element for {@code original}; if nothing matches, heals the locator.
     *
     * @throws org.openqa.selenium.NoSuchElementException when neither the original nor any healed
     *         candidate matches, with the intent in the message
     */
    public static WebElement find(WebDriver driver, By original, String intent) {
        By current = resolve(original);
        List<WebElement> found = driver.findElements(current);
        if (!found.isEmpty()) {
            return found.get(0);
        }
        if (current != original) {
            CACHE.remove(original.toString());
            found = driver.findElements(original);
            if (!found.isEmpty()) {
                return found.get(0);
            }
        }
        By healed = heal(driver, original, intent);
        return driver.findElement(healed);
    }

    private static By heal(WebDriver driver, By original, String intent) {
        AiAssistant ai = AiAssistant.get();
        if (ai.isOnline()) {
            By byAi = healWithClaude(driver, ai, original, intent);
            if (byAi != null) {
                return byAi;
            }
        }
        By byHeuristic = healWithHeuristics(driver, original, intent);
        if (byHeuristic != null) {
            return byHeuristic;
        }
        throw new org.openqa.selenium.NoSuchElementException(
                "No element for \"" + intent + "\" (locator " + original + ") and no healed locator matched either.");
    }

    private static By healWithClaude(WebDriver driver, AiAssistant ai, By original, String intent) {
        String system = """
                You repair Selenium locators for a test automation framework.
                Given the intent of an element, the locator that no longer matches, and the page's HTML,
                answer with a single JSON object and nothing else:
                {"type":"css"|"xpath","value":"<locator>","reason":"<one short sentence>"}
                Prefer stable attributes (id, name, data-*, aria-label, visible text) over positions or styling classes.
                The locator must match exactly the element described by the intent.""";
        String user = "Intent: " + intent + "\nBroken locator: " + original + "\nPage HTML:\n" + DomSnapshot.capture(driver);
        return ai.ask(system, user, 1024).map(reply -> {
            try {
                JsonNode json = JSON.readTree(AiAssistant.unfence(reply));
                String type = json.path("type").asText("css");
                String value = json.path("value").asText();
                String reason = json.path("reason").asText("");
                By candidate = "xpath".equalsIgnoreCase(type) ? By.xpath(value) : By.cssSelector(value);
                if (!driver.findElements(candidate).isEmpty()) {
                    record(original, candidate, intent, "claude", reason);
                    return candidate;
                }
                LOG.warn("Claude proposed {} for \"{}\" but it matches nothing", candidate, intent);
            } catch (IOException | RuntimeException e) {
                LOG.warn("Could not use Claude's locator proposal: {}", e.toString());
            }
            return null;
        }).orElse(null);
    }

    private static By healWithHeuristics(WebDriver driver, By original, String intent) {
        for (By candidate : heuristicCandidates(original, intent)) {
            try {
                if (!driver.findElements(candidate).isEmpty()) {
                    record(original, candidate, intent, "heuristic", "matched a conventional locator built from the intent");
                    return candidate;
                }
            } catch (RuntimeException ignored) {
                // invalid candidate for this page, try the next
            }
        }
        return null;
    }

    /** Candidates derived from the intent text and the tokens of the broken locator. */
    static List<By> heuristicCandidates(By original, String intent) {
        List<By> candidates = new ArrayList<>();
        String quoted = intent.trim();
        Matcher m = Pattern.compile("[\"']([^\"']+)[\"']").matcher(intent);
        if (m.find()) {
            quoted = m.group(1);
        } else {
            // "Book now link of a room card" -> "Book now"
            quoted = quoted.replaceAll("(?i)\\s+(link|button|field|input|checkbox|heading|menu|tab|icon|card)s?\\b.*$", "");
        }
        String text = quoted.trim();
        boolean isField = intent.matches("(?i).*\\b(field|input|textarea|text ?box|select|dropdown)\\b.*");
        if (!text.isEmpty()) {
            String lit = xpathLiteral(text);
            if (isField) {
                // form controls first: by placeholder / aria-label / name / id, then via the label text
                candidates.add(By.xpath("//*[self::input or self::textarea or self::select][@placeholder=" + lit
                        + " or @aria-label=" + lit + " or @name=" + lit.toLowerCase() + " or @id=" + lit.toLowerCase() + "]"));
                candidates.add(By.xpath("//*[self::input or self::textarea or self::select][@id=//label[normalize-space()=" + lit + "]/@for]"));
                candidates.add(By.xpath("//label[normalize-space()=" + lit + "]/following::*[self::input or self::textarea or self::select][1]"));
            }
            candidates.add(By.xpath("//*[self::a or self::button or self::input[@type='submit' or @type='button']][normalize-space()=" + lit + " or @value=" + lit + "]"));
            candidates.add(By.xpath("//*[@aria-label=" + lit + " or @placeholder=" + lit + " or @title=" + lit + "]"));
            candidates.add(By.xpath("//*[self::a or self::button][contains(normalize-space()," + lit + ")]"));
        }
        for (String token : tokens(original)) {
            candidates.add(By.cssSelector("[id*='" + token + "' i], [name*='" + token + "' i], [data-testid*='" + token + "' i]"));
        }
        return candidates;
    }

    /** Words of the broken locator that look like identifiers (e.g. "book-now" -> book, now). */
    private static List<String> tokens(By original) {
        String value = original.toString().replaceAll("^By\\.\\w+:\\s*", "");
        List<String> tokens = new ArrayList<>();
        for (String word : value.split("[^A-Za-z0-9]+")) {
            String w = word.toLowerCase();
            if (w.length() >= 4 && !List.of("legacy", "input", "button", "class", "xpath", "normalize", "space", "contains").contains(w)) {
                tokens.add(w);
            }
        }
        return tokens;
    }

    private static String xpathLiteral(String s) {
        return s.contains("'") ? "concat('" + s.replace("'", "',\"'\",'") + "')" : "'" + s + "'";
    }

    private static void record(By original, By healed, String intent, String source, String reason) {
        CACHE.put(original.toString(), healed);
        HealEvent event = new HealEvent(intent, original.toString(), healed.toString(), source, reason);
        EVENTS.get().add(event);
        LOG.info("Healed locator {}", event.describe());
        persist();
    }

    /** Writes every healed locator of this run to target/ai/heals.json so they can be fixed in the page objects. */
    private static synchronized void persist() {
        try {
            Path file = Path.of(ConfigReader.get("ai.heal.cache"));
            Files.createDirectories(file.getParent());
            ObjectNode root = JSON.createObjectNode();
            synchronized (CACHE) {
                CACHE.forEach((k, v) -> root.put(k, v.toString()));
            }
            Files.writeString(file, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(root));
        } catch (IOException e) {
            LOG.warn("Could not write heal cache: {}", e.toString());
        }
    }
}

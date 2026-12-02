package com.pharmacy.ai;

import com.pharmacy.config.ConfigReader;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

/** A trimmed copy of the current page's HTML, small enough to send to the model. */
public final class DomSnapshot {

    private DomSnapshot() {
    }

    /**
     * Body HTML with scripts, styles, SVG paths, comments and inline base64 data removed, cut to
     * {@code ai.dom.max.chars}. Attributes that matter for locators (id, name, class, role, data-*,
     * aria-*, href, type, placeholder) are kept.
     */
    public static String capture(WebDriver driver) {
        String html;
        try {
            html = String.valueOf(((JavascriptExecutor) driver).executeScript(
                    "const c=document.body.cloneNode(true);"
                            + "c.querySelectorAll('script,style,noscript,svg,iframe,link,meta').forEach(e=>e.remove());"
                            + "return c.outerHTML;"));
        } catch (RuntimeException e) {
            html = driver.getPageSource();
        }
        html = html.replaceAll("(?s)<!--.*?-->", "")
                .replaceAll("data:[a-z/+;=]+base64,[A-Za-z0-9+/=]+", "data:...")
                .replaceAll("\\s+", " ");
        int max = ConfigReader.getInt("ai.dom.max.chars");
        return html.length() > max ? html.substring(0, max) + " ...[truncated]" : html;
    }

    /** Visible text of the page, cut to 4000 characters, for failure triage. */
    public static String visibleText(WebDriver driver) {
        try {
            String text = String.valueOf(((JavascriptExecutor) driver).executeScript("return document.body.innerText;"));
            text = text.replaceAll("\\s+", " ").trim();
            return text.length() > 4000 ? text.substring(0, 4000) + " ...[truncated]" : text;
        } catch (RuntimeException e) {
            return "";
        }
    }
}

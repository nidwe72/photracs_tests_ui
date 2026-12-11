package cyrodracs.testkit;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.regex.Pattern;

/**
 * Helpers for a Flutter web app with semantics switched on
 * ({@code --dart-define=E2E=true}). Behaviour behind each helper:
 * testing.md T4.3.
 */
public final class FlutterUi {
    private FlutterUi() {}

    /** Opens the app and waits until Flutter has built its semantics tree. */
    public static void open(Page page) {
        page.navigate(UiTestConfig.appUrl());
        page.locator("flt-semantics").first()
                .waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.ATTACHED));
    }

    /**
     * Double-taps an element. Playwright's {@code dblclick()} does not work:
     * the two clicks come within a few ms, and Flutter's double-tap
     * recognizer ignores a second tap less than 40 ms after the first. Nodes
     * without a tap handler also carry {@code pointer-events: none}, hence
     * the forced clicks.
     */
    public static void doubleTap(Page page, Locator target) {
        Locator.ClickOptions force = new Locator.ClickOptions().setForce(true);
        target.click(force);
        page.waitForTimeout(100);
        target.click(force);
    }

    /**
     * Runs {@code action} and waits for the GraphQL response of the named
     * operation (e.g. {@code ViewData}, the query of an entity list).
     */
    public static void waitForGraphQl(Page page, String operationName, Runnable action) {
        String marker = "query " + operationName;
        page.waitForResponse(
                r -> r.url().endsWith("/graphql")
                        && r.request().postData() != null
                        && r.request().postData().contains(marker),
                action);
    }

    /**
     * A grid cell found by its text. A cell's text appears twice in the
     * semantics tree (cell text + tooltip, testing.md T4.3), so this matches
     * "text text" and not, e.g., a menu node with the same name. Until the
     * cells have test IDs (T9.6).
     */
    public static Locator gridCellByText(Page page, String text) {
        String q = jsRegexQuote(text);
        return page.getByText(Pattern.compile("^" + q + "\\s+" + q + "$")).first();
    }

    /**
     * Escapes regex characters for a pattern Playwright evaluates in the
     * browser. {@code Pattern.quote} does not work there: its {@code \Q...\E}
     * syntax is Java-only.
     */
    public static String jsRegexQuote(String s) {
        return s.replaceAll("[.*+?^${}()|\\[\\]\\\\/-]", "\\\\$0");
    }

    /**
     * Opens an entity list from the navigation tree by its label and waits
     * for its data. Until the menu nodes have test IDs (testing.md T9.6) the
     * node is found by its text.
     */
    public static void openListByLabel(Page page, String label) {
        Locator node = page.getByText(label, new Page.GetByTextOptions().setExact(true)).first();
        waitForGraphQl(page, "ViewData", () -> doubleTap(page, node));
    }
}

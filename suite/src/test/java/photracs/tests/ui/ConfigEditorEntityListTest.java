package photracs.tests.ui;

import com.google.gson.JsonElement;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitForSelectorState;
import cyrodracs.testkit.FlutterUi;
import cyrodracs.testkit.GraphQl;
import cyrodracs.testkit.TestIds;
import cyrodracs.testkit.UiTest;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

/**
 * The config editor's Entity drop-down offers the backend's entity type
 * names (query entityTypeNames, separation phase S2b, decision UC):
 * alphabetical (R5-QB), the stored value shown. Snapshot fact: the form
 * camera has the entity CAMERA. The menu builds only its visible rows, so
 * the test scrolls through it and compares the collected rows with the
 * backend's answer.
 */
@UiTest
@Order(6)
class ConfigEditorEntityListTest {

    @Test
    void entityDropDownOffersTheBackendsNamesInOrder(Page page) {
        List<String> expected = new ArrayList<>();
        for (JsonElement e : GraphQl.query("{ entityTypeNames }", Map.of()).getAsJsonArray("entityTypeNames")) {
            expected.add(e.getAsString());
        }
        assertTrue(expected.contains("SOURCE_KEY_HISTORY"), expected.toString());

        FlutterUi.open(page);
        FlutterUi.waitForGraphQlContaining(page, "appConfig {",
                () -> page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions().setName("Admin")).click());
        expand(page, "default", 0);
        expand(page, "dataForms", 1);
        Locator form = page.getByTestId(TestIds.configTreeNode("camera")).first();
        // A click on a tree row arrives as a semantics tap (no double tap):
        // select the row, then open it with Enter, as with the keyboard.
        FlutterUi.click(form);
        FlutterUi.nextFrames(page);
        FlutterUi.waitForGraphQl(page, "EntityTypeNames", () -> page.keyboard().press("Enter"));

        Locator entity = page.getByTestId(TestIds.CONFIG_EDITOR_ENTITY);
        page.waitForCondition(() -> "CAMERA".equals(lastLine(entity)));
        assertEquals("CAMERA", lastLine(entity), "stored value shown");

        FlutterUi.click(entity);
        Locator items = page.getByRole(AriaRole.MENUITEM);
        page.waitForCondition(() -> items.count() >= 2);
        List<String> visible = texts(items);
        assertEquals("(none)", visible.get(0), "first row: no entity");
        List<String> firstRows = visible.subList(1, visible.size());
        assertEquals(firstRows.stream().sorted().toList(), firstRows, "visible rows sorted");

        List<String> all = scrollThrough(page, items);
        assertEquals(expected, all, "menu rows = entityTypeNames");
        page.keyboard().press("Escape");
    }

    /** Opens a tree row with its chevron (left in the row, indented 16 px per level). */
    private static void expand(Page page, String code, int depth) {
        Locator row = page.getByTestId(TestIds.configTreeNode(code)).first();
        row.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.ATTACHED));
        var box = row.boundingBox();
        row.click(new Locator.ClickOptions().setForce(true)
                .setPosition(depth * 16 + 12, box.height / 2));
        FlutterUi.nextFrames(page);
    }

    private static String lastLine(Locator element) {
        String t = element.textContent();
        if (t == null || t.isBlank()) t = element.getAttribute("aria-label");
        List<String> lines = t == null ? List.of()
                : t.strip().lines().map(String::strip).filter(l -> !l.isEmpty()).toList();
        return lines.isEmpty() ? "" : lines.get(lines.size() - 1);
    }

    private static List<String> texts(Locator items) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < items.count(); i++) out.add(FlutterUi.text(items.nth(i)));
        return out;
    }

    /** Wheels down through the open menu and collects its rows in order, without "(none)". */
    private static List<String> scrollThrough(Page page, Locator items) {
        List<String> all = new ArrayList<>();
        var box = items.first().boundingBox();
        page.mouse().move(box.x + box.width / 2, box.y + box.height / 2);
        for (int round = 0; round < 60; round++) {
            boolean added = false;
            for (String t : texts(items)) {
                if ("(none)".equals(t) || t.isEmpty() || all.contains(t)) continue;
                all.add(t);
                added = true;
            }
            if (!added && round > 0) break;
            page.mouse().wheel(0, 200);
            FlutterUi.nextFrames(page); // Flutter draws the scrolled menu in its next frames (TK6)
        }
        return all;
    }
}

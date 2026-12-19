package photracs.tests.ui;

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

import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The expression editor shows the import block the backend compiles every
 * expression with (query expressionImports, separation phase S3a): the
 * framework packages, the app's model package from the setting
 * cyrodracs.app.model-package, java.util and java.time. Snapshot fact: the
 * expression cameraMountFilter. With the environment variable
 * S3A_SCREENSHOTS set to a folder, the open editor is also saved as a picture.
 */
@UiTest
@Order(10)
class ExpressionEditorImportsTest {

    @Test
    void theEditorShowsTheServedImportBlock(Page page) {
        String expected = GraphQl.query("{ expressionImports }", Map.of())
                .get("expressionImports").getAsString();
        assertTrue(expected.lines().anyMatch(l -> l.startsWith("import ") && !l.contains("sciens.cyrodracs.expression")
                && !l.contains("sciens.cyrodracs.appconfig") && !l.contains("java.")), "model package line: " + expected);

        FlutterUi.open(page);
        FlutterUi.waitForGraphQlContaining(page, "appConfig {",
                () -> page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions().setName("Admin")).click());
        expand(page, "default", 0);
        expand(page, "expressions", 1);
        Locator expr = page.getByTestId(TestIds.configTreeNode("cameraMountFilter")).first();
        FlutterUi.click(expr);
        FlutterUi.nextFrames(page);
        page.keyboard().press("Enter");
        FlutterUi.nextFrames(page);

        Locator edit = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Edit Source"));
        edit.waitFor();
        FlutterUi.waitForGraphQl(page, "ExpressionImports", () -> FlutterUi.click(edit));

        Locator imports = page.getByTestId(TestIds.EXPRESSION_EDITOR_IMPORTS);
        imports.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.ATTACHED));
        page.waitForCondition(() -> lines(imports).equals(expected.lines().toList()));
        assertEquals(expected.lines().toList(), lines(imports), "editor shows the served imports");
        picture(page, "1-expression-editor-imports.png");

        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Cancel")).click();
    }

    private static List<String> lines(Locator element) {
        String t = element.textContent();
        if (t == null || t.isBlank()) t = element.getAttribute("aria-label");
        return t == null ? List.of() : t.strip().lines().map(String::strip).filter(l -> !l.isEmpty()).toList();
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

    private static void picture(Page page, String name) {
        String folder = System.getenv("S3A_SCREENSHOTS");
        if (folder == null || folder.isBlank()) return;
        page.screenshot(new Page.ScreenshotOptions().setPath(Paths.get(folder, name)));
    }
}

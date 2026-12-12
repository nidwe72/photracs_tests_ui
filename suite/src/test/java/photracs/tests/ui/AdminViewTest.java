package photracs.tests.ui;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import cyrodracs.testkit.FlutterUi;
import cyrodracs.testkit.GraphQl;
import cyrodracs.testkit.UiTest;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * Smoke flow 9 (testing.md T7): the admin tab loads the configuration tree
 * (read-only). The tree starts collapsed: header + root node.
 */
@UiTest
@Order(5)
class AdminViewTest {

    @Test
    void configEditorLoadsTheTree(Page page) {
        String root = GraphQl.query("{ appConfig { code } }", Map.of())
                .getAsJsonObject("appConfig").get("code").getAsString();
        FlutterUi.open(page);
        FlutterUi.waitForGraphQlContaining(page, "appConfig {",
                () -> page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions().setName("Admin")).click());
        assertThat(FlutterUi.textOnPage(page, "Config Tree")).isAttached();
        assertThat(FlutterUi.textOnPage(page, root)).isAttached();
    }

    /** The Config issues tab lists the stored configuration's problems. */
    @Test
    void configIssuesAreListed(Page page) {
        int expected = GraphQl.query("{ configIssues { code } }", Map.of())
                .getAsJsonArray("configIssues").size();
        FlutterUi.open(page);
        page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions().setName("Admin")).click();
        FlutterUi.waitForGraphQl(page, "ConfigIssues",
                () -> page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions().setName("Config issues")).click());
        assertThat(FlutterUi.textOnPage(page, "Config issues (" + expected + ")")).isAttached();
        if (expected > 0) {
            assertThat(page.getByTestId(cyrodracs.testkit.TestIds.configIssue(0))).isAttached();
        }
    }
}

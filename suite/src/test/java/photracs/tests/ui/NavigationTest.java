package photracs.tests.ui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import cyrodracs.testkit.EntityForm;
import cyrodracs.testkit.EntityList;
import cyrodracs.testkit.FlutterUi;
import cyrodracs.testkit.GraphQl;
import cyrodracs.testkit.TestIds;
import cyrodracs.testkit.UiTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.extension.TestWatcher;

import java.util.Map;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Navigation and state (bug-fix plan B6): an open form with unsaved
 * values survives a switch to the Admin tab, the hidden App tab leaves no
 * test IDs behind, a configuration change shows a notice, and a menu
 * double-click asks before discarding unsaved values. Uses the test form
 * e2eFields on camera 214 "Nikon F2S"; nothing is saved.
 */
@UiTest
@Order(6)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class NavigationTest {

    private static final String CHANGED = "Nikon F2S (edited)";
    private EntityForm form;

    @BeforeAll
    void openForm(Page page) {
        FlutterUi.open(page);
        EntityList list = EntityList.open(page, "e2eFieldsList");
        list.filter("name", "Nikon F2S");
        form = list.edit(214, "e2eFields");
        form.field("e2eName").fill(CHANGED);
    }

    /**
     * The tests build on each other (an open form with unsaved values, then the cameras list). A failed
     * test can leave a dialog or another screen open, and every later test of the class would then time
     * out too; after a failure the next test starts on a freshly loaded app and gets the state it builds
     * on: the edited form for the first three tests, the cameras list for the fourth (TK6c).
     */
    private boolean reload;

    @RegisterExtension
    final TestWatcher afterFailure = new TestWatcher() {
        @Override
        public void testFailed(ExtensionContext context, Throwable cause) {
            reload = true;
        }
    };

    @BeforeEach
    void reloadAfterFailure(Page page, TestInfo info) {
        if (!reload) return;
        reload = false;
        int order = info.getTestMethod().map(m -> m.getAnnotation(Order.class)).map(Order::value).orElse(0);
        if (order <= 3) {
            openForm(page);
        } else {
            FlutterUi.open(page);
            if (order == 4) EntityList.open(page, "cameras");
        }
    }

    @Test
    @Order(1)
    void anOpenFormSurvivesATabSwitch(Page page) {
        tab(page, "Admin").click();
        assertThat(FlutterUi.textOnPage(page, "Config Tree")).isAttached();
        // The App tab stays alive while hidden, but leaves no test IDs on the page
        assertThat(page.locator("[flt-semantics-identifier^='menu.']")).hasCount(0);
        assertThat(page.locator("[flt-semantics-identifier^='field.e2eFields.']")).hasCount(0);

        FlutterUi.waitForGraphQlContaining(page, "appConfig {", () -> tab(page, "App").click());
        assertEquals(CHANGED, form.field("e2eName").value());
    }

    @Test
    @Order(2)
    void aConfigurationChangeShowsANotice(Page page) {
        // Saving the view's label unchanged is a configuration change (new version)
        GraphQl.query("mutation { setAppConfigChildValues(input: {id: 100150, values: "
                + "[{typeCode: \"ViewNodeLabel\", code: \"E2E Fields\"}]}) { version } }", Map.of());
        tab(page, "Admin").click();
        FlutterUi.waitForGraphQlContaining(page, "appConfig {", () -> tab(page, "App").click());

        Locator notice = page.getByTestId(TestIds.NOTICE_CONFIG_CHANGED);
        notice.waitFor();
        FlutterUi.click(page.getByTestId(TestIds.NOTICE_CONFIG_CHANGED_RELOAD));
        notice.waitFor(new Locator.WaitForOptions().setState(com.microsoft.playwright.options.WaitForSelectorState.DETACHED));
        assertEquals(CHANGED, form.field("e2eName").value(), "reloading the form keeps the typed values");
    }

    @Test
    @Order(3)
    void aMenuDoubleClickAsksBeforeDiscarding(Page page) {
        Locator cameras = page.getByTestId(TestIds.menu("cameras"));
        FlutterUi.doubleTap(page, cameras);
        Locator cancel = page.getByTestId(TestIds.DIALOG_CANCEL);
        cancel.waitFor();
        FlutterUi.click(cancel);
        assertEquals(CHANGED, form.field("e2eName").value(), "cancel keeps the form");

        FlutterUi.doubleTap(page, cameras);
        Locator discard = page.getByTestId(TestIds.DIALOG_CONFIRM);
        discard.waitFor();
        FlutterUi.waitForGraphQl(page, "ViewData", () -> FlutterUi.click(discard));
        assertTrue(EntityList.current(page, "cameras").total() > 0);
    }

    @Test
    @Order(4)
    void noAddOnNikon(Page page) {
        // viewIntegration.md V5: "+" switched off on the filtered view
        // Nikon (V0002), still on cameras; editing stays on both
        EntityList cameras = EntityList.current(page, "cameras");
        assertThat(page.getByTestId(TestIds.gridButton("cameras", "add"))).hasCount(1);

        EntityList nikon = EntityList.open(page, "Nikon");
        String first = nikon.rowIds("name").get(0);
        assertThat(page.getByTestId(TestIds.rowAction("Nikon", first, "edit"))).hasCount(1);
        assertThat(page.getByTestId(TestIds.gridButton("Nikon", "add"))).hasCount(0);
    }

    @Test
    @Order(5)
    void onlyTheAppAndAdminTabs(Page page) {
        // separation S4a: the demo tab Playground and the old Admin sub-tab Config are gone
        assertThat(tab(page, "App")).hasCount(1);
        assertThat(tab(page, "Admin")).hasCount(1);
        assertThat(tab(page, "Playground")).hasCount(0);
        tab(page, "Admin").click();
        assertThat(tab(page, "Config editor")).hasCount(1);
        assertThat(tab(page, "Config issues")).hasCount(1);
        assertThat(tab(page, "Config")).hasCount(0);
        tab(page, "App").click();
    }

    private static Locator tab(Page page, String name) {
        return page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions().setName(name).setExact(true));
    }
}

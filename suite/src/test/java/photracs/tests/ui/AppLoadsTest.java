package photracs.tests.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.microsoft.playwright.Page;
import cyrodracs.testkit.EntityList;
import cyrodracs.testkit.FlutterUi;
import cyrodracs.testkit.GraphQl;
import cyrodracs.testkit.UiTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.util.Map;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Smoke flow 1 (testing.md T7): the app loads, the menu shows every view
 * node of the configuration, and the producer list shows the data of the
 * right database (canary). The menu nodes include the lists inside groups.
 * The app bar and the browser tab show the application's name from the
 * backend setting (query appInfo; separation S4a, QF2).
 */
@UiTest
@Order(1)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AppLoadsTest {

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    @Test
    @Order(1)
    void menuShowsEveryViewNode(Page page) {
        // groups and their children (lens model update A0: the lists sit in menu groups);
        // the e2e group of test-config nests 5 levels deep
        String fields = "code";
        for (int i = 0; i < 5; i++) fields = "code children { " + fields + " }";
        JsonArray views = GraphQl.query("{ appConfig { viewTree { " + fields + " } } }", Map.of())
                .getAsJsonObject("appConfig").getAsJsonArray("viewTree");
        assertTrue(views.size() > 0, "no view nodes in the configuration");
        assertTrue(assertMenuNodes(page, views) > views.size(), "no view nodes below the root");
    }

    /** Asserts a menu node for every view in the tree; returns how many there are. */
    private static int assertMenuNodes(Page page, JsonArray views) {
        int count = 0;
        for (JsonElement v : views) {
            JsonObject view = v.getAsJsonObject();
            assertThat(FlutterUi.menuNode(page, view.get("code").getAsString())).isAttached();
            count++;
            if (view.has("children") && view.get("children").isJsonArray()) {
                count += assertMenuNodes(page, view.getAsJsonArray("children"));
            }
        }
        return count;
    }

    @Test
    @Order(2)
    void titleShowsTheAppName(Page page) {
        String name = GraphQl.query("{ appInfo { name } }", Map.of())
                .getAsJsonObject("appInfo").get("name").getAsString();
        assertEquals("photracs", name);
        assertThat(FlutterUi.textOnPage(page, name)).isAttached();
        assertThat(page).hasTitle(name);
    }

    @Test
    @Order(3)
    void producerListShowsDatabaseContent(Page page) {
        JsonObject viewData = GraphQl.query("""
                query ($code: String!) {
                  viewData(viewNodeCode: $code, page: 0, size: 10) { items totalCount }
                }""", Map.of("code", "cameraProducers")).getAsJsonObject("viewData");
        assertTrue(viewData.get("totalCount").getAsInt() > 0,
                "canary: no producers in the database, wrong DB?");
        JsonObject first = viewData.getAsJsonArray("items").get(0).getAsJsonObject();

        EntityList producers = EntityList.open(page, "cameraProducers");

        // the producer's name comes from its company (lens phase L3b)
        assertEquals(first.get("company.name").getAsString(),
                producers.cellText(first.get("id").getAsInt(), "company.name"));
    }
}

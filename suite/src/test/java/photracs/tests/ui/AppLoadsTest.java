package photracs.tests.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.microsoft.playwright.Page;
import cyrodracs.testkit.FlutterUi;
import cyrodracs.testkit.GraphQl;
import cyrodracs.testkit.UiTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.util.Map;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Smoke flow 1 (testing.md T7): the app loads, the menu shows the view
 * nodes, and the producer list shows the data of the right database
 * (canary). Uses text locators; test IDs come with T9.6.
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
    void menuShowsViewNodes(Page page) {
        for (String label : new String[] {"CameraProducers", "Cameras", "Camera Lens Mounts"}) {
            assertThat(page.getByText(label, new Page.GetByTextOptions().setExact(true)).first())
                    .isVisible();
        }
    }

    @Test
    @Order(2)
    void producerListShowsDatabaseContent(Page page) {
        // Expected value from the backend: first page of the list, as the app requests it.
        JsonObject viewData = GraphQl.query("""
                query ($code: String!) {
                  viewData(viewNodeCode: $code, page: 0, size: 10) { items totalCount }
                }""", Map.of("code", "cameraProducers")).getAsJsonObject("viewData");
        assertTrue(viewData.get("totalCount").getAsInt() > 0,
                "canary: no producers in the database, wrong DB?");
        JsonArray items = viewData.getAsJsonArray("items");
        String firstName = items.get(0).getAsJsonObject().get("name").getAsString();

        FlutterUi.openListByLabel(page, "CameraProducers");

        assertThat(FlutterUi.gridCellByText(page, firstName)).isAttached();
    }
}

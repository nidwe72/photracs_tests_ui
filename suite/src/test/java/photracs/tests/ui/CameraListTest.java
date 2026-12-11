package photracs.tests.ui;

import com.google.gson.JsonArray;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Smoke flows 2–4 (testing.md T7): the camera list shows the total and
 * pages; filtering and sorting change the rows; the filtered view "Nikon"
 * shows only Nikon cameras. Expected values come from GraphQL.
 */
@UiTest
@Order(3)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CameraListTest {

    private EntityList cameras;

    @BeforeAll
    void openList(Page page) {
        FlutterUi.open(page);
        cameras = EntityList.open(page, "cameras");
    }

    private static JsonObject viewData(String view, int page, String sortField, String sortDir) {
        String sort = sortField == null ? "" : ", userSort: [{field: \"" + sortField + "\", direction: " + sortDir + "}]";
        return GraphQl.query("query ($v: String!, $p: Int) { viewData(viewNodeCode: $v, page: $p, size: 10" + sort
                        + ") { items totalCount } }", Map.of("v", view, "p", page))
                .getAsJsonObject("viewData");
    }

    private static List<String> ids(JsonArray items) {
        List<String> out = new ArrayList<>();
        items.forEach(i -> out.add(i.getAsJsonObject().get("id").getAsString()));
        return out;
    }

    @Test
    @Order(1)
    void totalAndFirstPageMatchTheBackend() {
        JsonObject expected = viewData("cameras", 0, null, null);
        assertEquals(expected.get("totalCount").getAsInt(), cameras.total());
        assertEquals(ids(expected.getAsJsonArray("items")), cameras.rowIds("name"));
    }

    @Test
    @Order(2)
    void nextAndPreviousPage() {
        List<String> page1 = cameras.rowIds("name");
        cameras.nextPage();
        assertEquals(ids(viewData("cameras", 1, null, null).getAsJsonArray("items")), cameras.rowIds("name"));
        cameras.previousPage();
        assertEquals(page1, cameras.rowIds("name"));
    }

    @Test
    @Order(3)
    void filterByName() {
        cameras.filter("name", "Nikon F2S");
        List<String> rows = cameras.rowIds("name");
        assertEquals(List.of("214", "215"), rows, "cameras whose name contains 'Nikon F2S'");
        assertEquals("Nikon F2S", cameras.cellText(214, "name"));
        cameras.filter("name", "");
    }

    @Test
    @Order(4)
    void sortByName() {
        cameras.toggleSort("name"); // ascending
        assertEquals(ids(viewData("cameras", 0, "name", "ASC").getAsJsonArray("items")), cameras.rowIds("name"));
        cameras.toggleSort("name"); // descending
        assertEquals(ids(viewData("cameras", 0, "name", "DESC").getAsJsonArray("items")), cameras.rowIds("name"));
        cameras.toggleSort("name"); // off
    }

    @Test
    @Order(5)
    void filteredViewShowsOnlyNikon(Page page) {
        EntityList nikon = EntityList.open(page, "Nikon");
        assertEquals(viewData("Nikon", 0, null, null).get("totalCount").getAsInt(), nikon.total());
        for (String id : nikon.rowIds("name")) {
            String producer = nikon.cellText(id, "producer");
            assertEquals(true, producer.startsWith("Nikon"), "row " + id + " has producer '" + producer + "'");
        }
    }
}

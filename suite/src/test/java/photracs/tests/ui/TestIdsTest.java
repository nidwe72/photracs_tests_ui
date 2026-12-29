package photracs.tests.ui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.microsoft.playwright.Page;
import cyrodracs.testkit.EntityForm;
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
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The test IDs of testing.md T4.2 are present on the main screens: entity
 * list, a form, a form with a GRID element. Expected element and column
 * codes come from the configuration (GraphQL), so a field without an ID
 * shows up here first.
 */
@UiTest
@Order(2)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TestIdsTest {

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    private static void assertIds(Page page, List<String> expected) {
        Set<String> present = new TreeSet<>(FlutterUi.allIds(page));
        List<String> missing = new ArrayList<>(expected);
        missing.removeAll(present);
        assertTrue(missing.isEmpty(), "missing test IDs: " + missing);
    }

    /**
     * The Inputs and Tables of the form, in order, read from its tree ({@code dataForms.tree}; the flat
     * list {@code dataForms.elements} is gone since framework 0.9.0, renderables.md RN15.9).
     */
    private static List<String> formElements(String form) {
        for (JsonElement f : GraphQl.query("{ appConfig { dataForms { code tree } } }", Map.of())
                .getAsJsonObject("appConfig").getAsJsonArray("dataForms")) {
            JsonObject o = f.getAsJsonObject();
            if (o.get("code").getAsString().equals(form)) {
                JsonElement raw = o.get("tree");
                JsonObject tree = raw.isJsonPrimitive() ? JsonParser.parseString(raw.getAsString()).getAsJsonObject()
                        : raw.getAsJsonObject();
                List<String> codes = new ArrayList<>();
                JsonObject content = tree.getAsJsonObject("content");
                if (content != null && content.has("children")) {
                    for (JsonElement c : content.getAsJsonArray("children")) {
                        String kind = c.getAsJsonObject().get("kind").getAsString();
                        if (kind.equals("DataFormElement") || kind.equals("Table")) {
                            codes.add(c.getAsJsonObject().get("code").getAsString());
                        }
                    }
                }
                return codes;
            }
        }
        throw new AssertionError("form not in configuration: " + form);
    }

    @Test
    @Order(1)
    void entityList(Page page) {
        EntityList.open(page, "cameras");
        assertIds(page, List.of(
                "path.0", "grid.cameras", "grid.cameras.total",
                "grid.cameras.add", "grid.cameras.clearFilters", "grid.cameras.reload",
                "grid.cameras.page.first", "grid.cameras.page.prev",
                "grid.cameras.page.next", "grid.cameras.page.last",
                "sort.cameras.name", "filter.cameras.name", "filter.cameras.producer",
                "grid.cameras.row.1.edit", "grid.cameras.row.1.name",
                "grid.cameras.row.1.producer", "grid.cameras.row.1.delete"));
    }

    @Test
    @Order(2)
    void form(Page page) {
        EntityForm form = EntityList.current(page, "cameras").edit(1, "camera");
        List<String> expected = new ArrayList<>(List.of("path.0", "path.1", "form.camera", "form.camera.save"));
        formElements("camera").forEach(e -> expected.add("field.camera." + e));
        assertIds(page, expected);
        form.back(0);
    }

    @Test
    @Order(3)
    void formWithGrid(Page page) {
        // Pentax (id 7) has lens mount assignments in the snapshot.
        EntityList.open(page, "cameraProducers").edit(7, "cameraProducer");
        page.getByTestId("grid.cameraProducer.lensMountMappings.row.2.cameraLensMount")
                .waitFor(new com.microsoft.playwright.Locator.WaitForOptions()
                        .setState(com.microsoft.playwright.options.WaitForSelectorState.ATTACHED));
        List<String> expected = new ArrayList<>(List.of("form.cameraProducer", "form.cameraProducer.save",
                "grid.cameraProducer.lensMountMappings",
                "grid.cameraProducer.lensMountMappings.add",
                "sort.cameraProducer.lensMountMappings.cameraLensMount",
                "filter.cameraProducer.lensMountMappings.cameraLensMount",
                "grid.cameraProducer.lensMountMappings.row.2.edit",
                "grid.cameraProducer.lensMountMappings.row.2.delete"));
        formElements("cameraProducer").forEach(e -> expected.add("field.cameraProducer." + e));
        assertIds(page, expected);
    }
}

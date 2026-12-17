package photracs.tests.ui;

import com.microsoft.playwright.Page;
import cyrodracs.testkit.EntityForm;
import cyrodracs.testkit.EntityList;
import cyrodracs.testkit.FlutterUi;
import cyrodracs.testkit.UiTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The lenses list of phase L4b (migration V0014, lenses.md L6.1, L13) and
 * the first real searchable select (filteredEntitySelect.md F9): the menu
 * shows the four groups with their lists (lenses.md L18.19 A0); the list holds the
 * 11,296 lenses of the snapshot (after V0024); "+" opens the lens form, whose model
 * select narrows the 7,789 models while typing; the version and generation
 * selects offer only the model's versions and the mount's generations
 * (V0031, lens model update A3a-2). Saves one lens (model
 * "Telastan 2000 mm f/10", which has one lens, on the mount M42) and
 * deletes it again.
 */
@UiTest
@Order(95)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LensListTest {

    private static final String MODEL = "Telastan 2000 mm f/10";

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    @Test
    @Order(1)
    void theMenuShowsTheFourGroupsWithTheirLists(Page page) {
        // lens model update A0 (V0023, decisions UN, IC); the e2e group of test-config follows
        List<String> views = FlutterUi.idsMatching(page, "menu.", "");
        assertEquals(List.of(
                "grpLenses", "lenses", "lensModels",
                "grpMounts", "cameraLensMounts", "lensMountMappings",
                "grpCompanies", "companies", "cameraProducers",
                "grpCameras", "cameras", "Nikon", "Minolta", "chinonCameras"),
                views.subList(0, 14), views.toString());
    }

    @Test
    @Order(2)
    void theListShowsAllLensesAndFiltersByModelName(Page page) {
        EntityList lenses = EntityList.open(page, "lenses");
        assertEquals(11296, lenses.total());
        lenses.filter("model.name", "Summilux");
        List<String> rows = lenses.rowIds("model.name");
        assertTrue(!rows.isEmpty(), "Summilux lenses");
        for (String id : rows) {
            assertTrue(lenses.cellText(id, "model.name").contains("Summilux"), lenses.cellText(id, "model.name"));
        }
        lenses.filter("model.name", "");
    }

    @Test
    @Order(3)
    void aLensCreatedWithPlusChoosesItsModelBySearching(Page page) {
        EntityList lenses = EntityList.open(page, "lenses");
        lenses.filter("model.name", MODEL);
        assertEquals(1, lenses.rowIds("model.name").size());

        EntityForm form = lenses.add("lensForm");
        assertTrue(form.field("model").isSearchable(), "7,789 models");
        form.field("model").choose(MODEL + " (1956)", "telastan 2000"); // the caption shows fromEarliest since A2c
        // required since V0031 (A3a-2, IB): the version of the chosen model (its caption is the model name while
        // the version has no name, VN) and the generation of the chosen mount (the "unknown" one of V0030)
        form.field("version").choose(MODEL);
        form.field("mount").choose("M42 (Zeiss Ikon)", "m42");
        form.field("generation").choose("unknown");
        form.field("applicationArea").choose("CAMERA"); // mandatory since V0025 (A1b); a new form starts empty
        form.field("mountCertainty").choose("PROBABLE"); // mandatory since V0026 (A2a)
        form.field("focalKind").choose("UNKNOWN"); // mandatory since V0033 (A3b-2)
        form.field("fromYear").fill("2026");
        form.save();

        lenses = EntityList.current(page, "lenses");
        lenses.filter("model.name", MODEL);
        List<String> rows = lenses.rowIds("model.name");
        assertEquals(2, rows.size(), rows.toString());
        EntityList list = lenses;
        String added = rows.stream().filter(id -> "M42".equals(list.cellText(id, "mount.name"))).findFirst().orElseThrow();
        lenses.delete(added);
        assertEquals(1, lenses.rowIds("model.name").size());
    }
}

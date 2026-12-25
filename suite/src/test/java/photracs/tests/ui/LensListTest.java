package photracs.tests.ui;

import com.microsoft.playwright.Page;
import cyrodracs.testkit.EntityForm;
import cyrodracs.testkit.EntityList;
import cyrodracs.testkit.FlutterUi;
import cyrodracs.testkit.FormGrid;
import cyrodracs.testkit.UiTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The lenses list of phase L4b (migration V0014, lenses.md L6.1, L13) and
 * the first real searchable select (filteredEntitySelect.md F9): the menu
 * shows the four groups with their lists (lenses.md L18.19 A0); the list holds the
 * 14,049 lenses of the snapshot (11,296 after V0024, more since B3, V0051). Since lens model update A3c-2
 * (V0035) the list has no "+": a new lens is added in its version's lens
 * table (model form, versions table, version form), with the version locked
 * and model and company shown through it; the generation select offers only
 * the mount's generations (V0031). Saves one lens (model
 * "Telastan 2000 mm f/10", which has one lens, on the mount M42) and
 * deletes it again.
 */
@UiTest
@Order(95)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LensListTest {

    private static final String MODEL = "Telastan 2000 mm f/10";
    /** Model, its one version (V0030) and its one lens (on the Unknown mount) in the snapshot. */
    private static final int MODEL_ID = 6723;
    private static final int VERSION_ID = 6723;
    private static final int LENS_ID = 9700;

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    @Test
    @Order(1)
    void theMenuShowsTheFourGroupsWithTheirLists(Page page) {
        // lens model update A0 (V0023, decisions UN, IC); the e2e group of test-config follows
        // the menu is longer than the window and Flutter builds only the nodes near it (B10): the ids before
        // and after scrolling to its last app list are joined
        List<String> views = new java.util.ArrayList<>(FlutterUi.idsMatching(page, "menu.", ""));
        FlutterUi.scrollMenuIntoWindow(FlutterUi.menuNode(page, "chinonCameras"));
        FlutterUi.nextFrames(page); // the frames that draw the scrolled menu (TK6)
        for (String id : FlutterUi.idsMatching(page, "menu.", "")) if (!views.contains(id)) views.add(id);
        FlutterUi.scrollMenuIntoWindow(FlutterUi.menuNode(page, "grpLenses"));
        assertEquals(List.of(
                "grpLenses", "lenses", "lensModels", "lensLines", // Lens Lines since B10 (V0062)
                "grpMounts", "cameraLensMounts", "lensMountMappings", "lensShutters", // Shutters since A4b (V0037)
                "imageFormats", // Image Formats since B2 (V0046)
                "grpCompanies", "companies", "cameraProducers", "brands", // Brands since B6 (V0050)
                "grpConstruction", "constructions", "constructionTypes", "patents", // Construction since B8 (V0057)
                "grpSources", "sources", // Sources since B5 (V0041)
                "grpMasterData", "filterSystems", "lensHoods", "focusDrives", // Master data since B3 (V0052)
                "lensFeatures", // Lens Features since B8 (V0057)
                "grpCameras", "cameras", "Nikon", "Minolta", "chinonCameras"),
                views.subList(0, 29), views.toString());
    }

    @Test
    @Order(2)
    void theListShowsAllLensesAndFiltersByModelName(Page page) {
        EntityList lenses = EntityList.open(page, "lenses");
        assertEquals(14049, lenses.total());
        lenses.filter("version.model.name", "Summilux");
        List<String> rows = lenses.rowIds("version.model.name");
        assertTrue(!rows.isEmpty(), "Summilux lenses");
        for (String id : rows) {
            assertTrue(lenses.cellText(id, "version.model.name").contains("Summilux"), lenses.cellText(id, "version.model.name"));
        }
        lenses.filter("version.model.name", "");
    }

    @Test
    @Order(3)
    void aLensIsAddedInItsVersionsLensTable(Page page) {
        // lens model update A3c-2 (V0035, decisions IL, VS): no "+" on the list nor in the model's
        // read-only lens overview; a new lens is added in its version's lens table, the version locked
        assertFalse(EntityList.open(page, "lenses").hasAdd(), "no + on the lenses list (VS)");
        EntityList models = EntityList.open(page, "lensModels");
        models.filter("name", MODEL);
        EntityForm model = models.edit(MODEL_ID, "lensModelForm");
        assertFalse(model.grid("lenses").hasAdd(), "the model's lens table is a read-only overview (IL)");
        EntityForm version = model.grid("versions").edit(VERSION_ID, "lensVersionForm");
        assertEquals(List.of(String.valueOf(LENS_ID)), version.grid("lenses").rowIds("mount"));

        EntityForm form = version.grid("lenses").add("lensForm");
        assertTrue(form.field("version").isLocked(), "the version is the locked parent");
        assertEquals(MODEL, form.field("version").value()); // the caption is the model name while the version has none
        assertEquals(MODEL, form.field("model").value(), "read-only text through the version");
        assertEquals("Astro-Berlin", form.field("company").value());
        // required: the generation of the chosen mount (the "unknown" one of V0030)
        // the mount's evaluation also decides the option table (A4b, V0037): wait for it, else its answer
        // can arrive while the next fields are filled
        FlutterUi.waitForGraphQl(page, "Evaluate", () -> form.field("mount").choose("M42 (Zeiss Ikon)", "m42"));
        form.field("generation").choose("unknown");
        // top to bottom (the dating block of B1, V0043, made the form longer; a radio is not scrolled to)
        form.field("focalKind").choose("UNKNOWN"); // mandatory since V0033 (A3b-2)
        form.field("applicationArea").choose("CAMERA"); // mandatory since V0025 (A1b); a new form starts empty
        form.field("fromEarliest").fill("2026"); // the lens dating of B1 (V0043, before fromYear)
        form.field("datingCertainty").choose("UNKNOWN"); // mandatory since V0043 (B1)
        form.field("mountCertainty").choose("PROBABLE"); // mandatory since V0026 (A2a)
        form.field("apertureMechanism").choose("UNKNOWN"); // mandatory since V0052 (B3)
        String body = form.save();
        assertFalse(body.contains("\"errors\""), body);

        FormGrid lenses = EntityForm.current(page, "lensVersionForm").grid("lenses");
        page.waitForCondition(() -> lenses.rowIds("mount").size() == 2);
        String added = lenses.rowIds("mount").stream().filter(id -> "M42".equals(lenses.cellText(id, "mount")))
                .findFirst().orElseThrow();
        lenses.deleteRow(added);
        page.waitForCondition(() -> lenses.rowIds("mount").size() == 1);
        EntityForm.current(page, "lensVersionForm").back(0);
        EntityList.current(page, "lensModels").filter("name", "");
    }
}

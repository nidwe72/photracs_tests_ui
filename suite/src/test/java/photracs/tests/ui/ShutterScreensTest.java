package photracs.tests.ui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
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

import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Shutter screens (lens model update A4b, V0037; lenses.md L18.8, L18.19):
 * the option table on the lens form, shown for a lens on a mount of kind
 * SHUTTER and, since BG1 (V0063), while it has rows; an option is added there and deleted again; the Shutters
 * list in "Mounts and shutters" with its sizes table; the shutter-producer
 * role on the company form. Facts from the snapshot (V0036): lens 535
 * "Agfa-Anastigmat (Agfa Standard)" on the mount "Shutter (leaf shutter)"
 * with option 1 to the size "unknown" of the shutter "unknown", whose
 * producer is the company "unknown"; lens 193 "A. Schacht
 * Edixa-M-Travenar-A 1:2,8/50 mm (M42)" on M42. Since B4 (V0053): the
 * Shutters list holds the six export shutters too; lens 2061 "Color-Heliar
 * 105 mm f/3.5" has a Synchro-Compur 0 and an unknown option, Copal (shutter
 * 4) its four sizes. With B4_SCREENSHOTS set to a folder, both forms are
 * also saved as pictures.
 */
@UiTest
@Order(112)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ShutterScreensTest {

    private static final String FORM = "lensForm";
    private static final String TABLE = "shutterOptions";
    private static final int SHUTTER_LENS = 535;
    private static final int M42_LENS = 193;
    /** "Telastan 2000 mm f/10": its model and its one version (V0030) have the id 6723 in the snapshot. */
    private static final String TELASTAN = "Telastan 2000 mm f/10";
    private static final int TELASTAN_ID = 6723;

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    private static void picture(Page page, String name) {
        String folder = System.getenv("B4_SCREENSHOTS");
        if (folder == null || folder.isBlank()) return;
        page.screenshot(new Page.ScreenshotOptions().setPath(Paths.get(folder, name)));
    }

    private static boolean tableShown(Page page) {
        return page.getByTestId("field." + FORM + "." + TABLE).count() > 0;
    }

    private static EntityForm openLens(Page page, String model, int id) {
        EntityList lenses = EntityList.open(page, "lenses");
        lenses.filter("version.model.name", model);
        String[] code = new String[1];
        FlutterUi.waitForGraphQl(page, "CheckDataForm", () -> code[0] = lenses.edit(id, FORM).code());
        return EntityForm.current(page, code[0]);
    }

    private static int savedId(String body) {
        JsonObject result = JsonParser.parseString(body).getAsJsonObject()
                .getAsJsonObject("data").getAsJsonObject("saveDataFormData");
        assertTrue(result.get("success").getAsBoolean(), body);
        return result.getAsJsonObject("data").get("entityId").getAsInt();
    }

    @Test
    @Order(1)
    void anOptionIsAddedOnAShutterLensAndDeletedAgain(Page page) {
        EntityForm lens = openLens(page, "Agfa-Anastigmat (Agfa Standard)", SHUTTER_LENS);
        page.waitForCondition(() -> tableShown(page));
        FormGrid options = lens.grid(TABLE);
        assertEquals(1, options.rowCount("certainty"));
        assertEquals("unknown", options.cellText(1, "size.shutter.name"));
        assertEquals("unknown", options.cellText(1, "size.size"));
        assertEquals("UNKNOWN", options.cellText(1, "certainty"));

        EntityForm option = options.add("lensShutterOptionForm");
        assertTrue(option.field("lens").isLocked(), "the parent reference, set by the server");
        option.field("size").choose("Compur · 1"); // since B4 (V0053) 26 sizes: one in the first window
        option.field("certainty").choose("PROBABLE");
        int id = savedId(option.save());

        FormGrid after = EntityForm.current(page, FORM).grid(TABLE);
        page.waitForCondition(() -> after.rowIds("certainty").contains(String.valueOf(id)));
        assertEquals("PROBABLE", after.cellText(id, "certainty"));
        assertEquals(2, after.rowCount("certainty"));
        String body = after.deleteRow(id);
        assertFalse(body.contains("\"errors\""), body);
        page.waitForCondition(() -> !after.rowIds("certainty").contains(String.valueOf(id)));
        EntityForm.current(page, FORM).back(0);
        EntityList.current(page, "lenses").filter("version.model.name", "");
    }

    @Test
    @Order(2)
    void theTableFollowsTheMount(Page page) {
        // a new lens: the table comes and goes with the Shutter mount
        EntityForm fresh = newTelastanLens(page);
        FlutterUi.waitForGraphQl(page, "Evaluate",
                () -> fresh.field("mount").choose("Shutter (leaf shutter)", "Shutter"));
        FlutterUi.nextFrames(page);
        page.waitForCondition(() -> tableShown(page));
        FlutterUi.waitForGraphQl(page, "Evaluate", () -> fresh.field("mount").choose("M42 (Zeiss Ikon)", "m42"));
        FlutterUi.nextFrames(page);
        page.waitForCondition(() -> !tableShown(page));
        fresh.discard();
        EntityList.current(page, "lensModels").filter("name", "");

        // a saved lens with an option keeps the table off the Shutter mount (BG1)
        EntityForm lens = openLens(page, "Agfa-Anastigmat (Agfa Standard)", SHUTTER_LENS);
        page.waitForCondition(() -> tableShown(page));
        FlutterUi.waitForGraphQl(page, "Evaluate", () -> lens.field("mount").choose("M42 (Zeiss Ikon)", "m42"));
        FlutterUi.nextFrames(page);
        assertTrue(tableShown(page), "BG1: its option keeps the table visible");
        lens.discard();
        EntityList.current(page, "lenses").filter("version.model.name", "");

        EntityForm m42 = openLens(page, "Edixa-M-Travenar-A 1:2,8/50 mm", M42_LENS);
        page.getByTestId("field." + FORM + ".mountCertainty").waitFor();
        assertFalse(tableShown(page), "no option table for a lens on M42");
        m42.back(0);
        EntityList.current(page, "lenses").filter("version.model.name", "");
    }

    /**
     * LB4 (gridElement.md G9.8.2): an option typed into a new lens on the
     * Shutter mount waits as a pending row; the mount is switched to M42
     * before the first save, so the table is hidden and the save drops the
     * row. Reopened, the lens has no option (the table stays hidden). The
     * lens is deleted again.
     */
    @Test
    @Order(7)
    void aPendingOptionOfANewLensSwitchedOffTheShutterMountIsNotSaved(Page page) {
        EntityForm form = newTelastanLens(page);
        FlutterUi.waitForGraphQl(page, "Evaluate",
                () -> form.field("mount").choose("Shutter (leaf shutter)", "Shutter"));
        FlutterUi.nextFrames(page);
        page.waitForCondition(() -> tableShown(page));
        EntityForm option = form.grid(TABLE).add("lensShutterOptionForm");
        option.field("size").choose("Compur · 1");
        option.field("certainty").choose("PROBABLE");
        EntityForm back = option.keepAsPending(FORM);
        page.waitForCondition(() -> tableShown(page));
        assertEquals(1, back.grid(TABLE).pendingIds("certainty").size(), "one pending option");

        FlutterUi.waitForGraphQl(page, "Evaluate", () -> back.field("mount").choose("M42 (Zeiss Ikon)", "m42"));
        FlutterUi.nextFrames(page);
        page.waitForCondition(() -> !tableShown(page));
        back.field("generation").choose("unknown");
        FlutterUi.waitForGraphQl(page, "Evaluate", () -> back.field("focalKind").choose("UNKNOWN"));
        FlutterUi.nextFrames(page);
        back.field("applicationArea").choose("CAMERA");
        back.field("datingCertainty").choose("UNKNOWN");
        back.field("mountCertainty").choose("PROBABLE");
        back.field("apertureMechanism").choose("UNKNOWN");
        int id = savedId(back.save());
        EntityForm.current(page, "lensVersionForm").back(0);
        EntityList.current(page, "lensModels").filter("name", "");

        EntityForm saved = openLens(page, TELASTAN, id);
        page.getByTestId("field." + FORM + ".mountCertainty").waitFor();
        FlutterUi.nextFrames(page);
        assertFalse(tableShown(page), "no option was saved, so the table of the M42 lens stays hidden");
        saved.back(0);
        EntityList lenses = EntityList.current(page, "lenses");
        lenses.filter("version.model.name", TELASTAN);
        String deleted = lenses.delete(id);
        assertFalse(deleted.contains("\"errors\""), deleted + " (a saved option would block the delete)");
        lenses.filter("version.model.name", "");
    }

    /** A new lens of the Telastan, added in its version's lens table (as LensFocalKindTest; VS). */
    private static EntityForm newTelastanLens(Page page) {
        EntityList models = EntityList.open(page, "lensModels");
        models.filter("name", TELASTAN);
        EntityForm model = models.edit(TELASTAN_ID, "lensModelForm");
        EntityForm version = model.grid("versions").edit(TELASTAN_ID, "lensVersionForm");
        return version.grid("lenses").add(FORM);
    }

    /**
     * BG1 (lenses.md L18.33, review F1): a saved lens with an option, moved
     * off the Shutter mount, still shows its option table; the option is
     * removed there and the lens can then be deleted. Before the fix the
     * table was hidden and the delete refused. The lens (Telastan on
     * Shutter) is made here and deleted at the end. With B4_SCREENSHOTS set,
     * the lens form off the Shutter mount with the option is saved as
     * bg1-lens-off-shutter-with-option.png.
     */
    @Test
    @Order(6)
    void aLensMovedOffTheShutterMountKeepsItsOptionsVisibleUntilTheyAreRemoved(Page page) {
        EntityForm form = newTelastanLens(page);
        FlutterUi.waitForGraphQl(page, "Evaluate",
                () -> form.field("mount").choose("Shutter (leaf shutter)", "Shutter"));
        form.field("generation").choose("unknown");
        FlutterUi.waitForGraphQl(page, "Evaluate", () -> form.field("focalKind").choose("UNKNOWN"));
        FlutterUi.nextFrames(page);
        form.field("applicationArea").choose("CAMERA");
        form.field("datingCertainty").choose("UNKNOWN");
        form.field("mountCertainty").choose("PROBABLE");
        form.field("apertureMechanism").choose("UNKNOWN");
        int id = savedId(form.save());
        EntityForm.current(page, "lensVersionForm").back(0);
        EntityList.current(page, "lensModels").filter("name", "");

        // an option on the Shutter mount
        EntityForm lens = openLens(page, TELASTAN, id);
        page.waitForCondition(() -> tableShown(page));
        EntityForm option = lens.grid(TABLE).add("lensShutterOptionForm");
        option.field("size").choose("Compur · 1");
        option.field("certainty").choose("PROBABLE");
        int optionId = savedId(option.save());

        // the mount changes to M42 and is saved: the table stays with its row
        EntityForm back = EntityForm.current(page, FORM);
        page.waitForCondition(() -> back.grid(TABLE).rowIds("certainty").contains(String.valueOf(optionId)));
        FlutterUi.waitForGraphQl(page, "Evaluate", () -> back.field("mount").choose("M42 (Zeiss Ikon)", "m42"));
        FlutterUi.nextFrames(page);
        assertTrue(tableShown(page), "the option keeps the table while the mount changes");
        back.field("generation").choose("unknown");
        savedId(back.save());
        FlutterUi.nextFrames(page);
        if (page.getByTestId("form." + FORM).count() > 0) EntityForm.current(page, FORM).back(0);
        EntityList.current(page, "lenses").filter("version.model.name", "");

        EntityForm moved = openLens(page, TELASTAN, id);
        page.waitForCondition(() -> tableShown(page));
        FormGrid options = moved.grid(TABLE);
        page.waitForCondition(() -> options.rowIds("certainty").contains(String.valueOf(optionId)));
        assertEquals(1, options.rowCount("certainty"));
        assertEquals("Compur", options.cellText(optionId, "size.shutter.name"));
        picture(page, "bg1-lens-off-shutter-mount.png");
        for (int i = 0; i < 3; i++) {
            FlutterUi.scrollIntoWindow(options.cell(optionId, "certainty"), page.getByTestId("form." + FORM));
        }
        picture(page, "bg1-lens-off-shutter-with-option.png");

        // the option is removed, then the lens can be deleted
        String body = options.deleteRow(optionId);
        assertFalse(body.contains("\"errors\""), body);
        // the last leftover row is gone: the table disappears at once (LB5, gridElement.md G9.8.3)
        page.waitForCondition(() -> !tableShown(page));
        assertFalse(tableShown(page), "no option left and not on Shutter: hidden right away");
        moved.back(0);
        EntityList lenses = EntityList.current(page, "lenses");
        lenses.filter("version.model.name", TELASTAN);
        String deleted = lenses.delete(id);
        assertFalse(deleted.contains("\"errors\""), deleted);
        assertFalse(lenses.rowIds("focalKind").contains(String.valueOf(id)));
        lenses.filter("version.model.name", "");
    }

    @Test
    @Order(3)
    void theShuttersListShowsTheUnknownShutterWithItsSize(Page page) {
        EntityList shutters = EntityList.open(page, "lensShutters");
        assertEquals(7, shutters.total(), "unknown + the six of B4 (V0053)");
        String id = "1"; // the shutter "unknown" (V0036)
        assertEquals("unknown", shutters.cellText(id, "name"));
        assertEquals("unknown", shutters.cellText(id, "producer.company.name"));
        EntityForm shutter = shutters.edit(id, "lensShutterForm");
        assertEquals("unknown", shutter.field("name").value());
        FormGrid sizes = shutter.grid("sizes");
        assertEquals(1, sizes.rowCount("size"));
        assertEquals("unknown", sizes.cellText(sizes.rowIds("size").get(0), "size"));
        shutter.back(0);
    }

    @Test
    @Order(5)
    void aLensWithANamedShutterAndTheCopalSizes(Page page) {
        // B4 (V0053): lens 2061 Color-Heliar 105 mm f/3.5: option 145 Synchro-Compur 0, option 827 unknown
        EntityForm lens = openLens(page, "Color-Heliar 105 mm f/3.5", 2061);
        page.waitForCondition(() -> tableShown(page));
        FormGrid options = lens.grid(TABLE);
        FlutterUi.scrollIntoWindow(options.cell(145, "certainty"), options.grid());
        assertEquals(2, options.rowCount("certainty"));
        assertEquals("Synchro-Compur", options.cellText(145, "size.shutter.name"));
        assertEquals("0", options.cellText(145, "size.size"));
        assertEquals("PROBABLE", options.cellText(145, "certainty"));
        assertEquals("unknown", options.cellText(827, "size.shutter.name"));
        picture(page, "b4-lens-shutter-options.png");
        lens.back(0);
        EntityList.current(page, "lenses").filter("version.model.name", "");

        EntityList shutters = EntityList.open(page, "lensShutters");
        assertEquals("Copal", shutters.cellText("4", "name"));
        assertEquals("Copal", shutters.cellText("4", "producer.company.name"));
        EntityForm copal = shutters.edit(4, "lensShutterForm");
        FormGrid sizes = copal.grid("sizes");
        FlutterUi.scrollIntoWindow(sizes.cell(18, "size"), sizes.grid());
        assertEquals(4, sizes.rowCount("size"));
        assertEquals("M62×0.75", sizes.cellText(17, "cellThread"));
        picture(page, "b4-shutter-copal.png");
        copal.back(0);
    }

    @Test
    @Order(4)
    void theCompanyUnknownHasTheShutterProducerRole(Page page) {
        EntityList companies = EntityList.open(page, "companies");
        companies.filter("name", "unknown");
        String id = companies.rowIds("name").stream()
                .filter(r -> "unknown".equals(companies.cellText(r, "name"))).findFirst().orElseThrow();
        EntityForm form = companies.edit(id, "companyForm");
        assertEquals(1, form.grid("shutterRoles").rowCount("fromYear"));
        assertEquals(0, form.grid("lensRoles").rowCount("fromYear"));
        form.back(0);
        EntityList.current(page, "companies").filter("name", "");
    }
}

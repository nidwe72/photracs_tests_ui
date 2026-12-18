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
 * Real mounts, generations and image formats (lens model update B2, V0045 /
 * V0046; lenses.md L18.6, L18.19): the mount form of a Fuji mount new in B2
 * and of Leica R with its real generation list, and the Image Formats list.
 * Facts from the snapshot (V0045): mount 134 "Fujifilm X", BAYONET, flange
 * 17.7, from 2012, default format APS-C; mount 65 "Leica R" with the
 * generations 1-cam, 2-cam, 3-cam, R-only, ROM and unknown. With the
 * environment variable B2_SCREENSHOTS set to a folder, both mount forms are
 * also saved as pictures there. Since AD (V0064) the adapters table stays
 * visible while it has rows, also on a mount of another kind.
 */
@UiTest
@Order(115)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class MountsAndFormatsTest {

    private static final String FORM = "cameraLensMount";
    private static final String TABLE = "adapters";
    /** "Soligor T4", kind ADAPTER_SYSTEM, without adapters in the snapshot (V0045). */
    private static final String T4 = "Soligor T4";
    private static final int T4_ID = 121;

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    private EntityForm openMount(Page page, String name, int id) {
        EntityList mounts = EntityList.open(page, "cameraLensMounts");
        mounts.filter("name", name);
        return mounts.edit(id, FORM);
    }

    private static void picture(Page page, String name) {
        String folder = System.getenv("B2_SCREENSHOTS");
        if (folder == null || folder.isBlank()) return;
        page.screenshot(new Page.ScreenshotOptions().setPath(Paths.get(folder, name)).setFullPage(true));
    }


    private static boolean tableShown(Page page) {
        return page.getByTestId("field." + FORM + "." + TABLE).count() > 0;
    }

    private static int savedId(String body) {
        JsonObject result = JsonParser.parseString(body).getAsJsonObject()
                .getAsJsonObject("data").getAsJsonObject("saveDataFormData");
        assertTrue(result.get("success").getAsBoolean(), body);
        return result.getAsJsonObject("data").get("entityId").getAsInt();
    }

    /** Saves the open mount form and leaves it, whether the save closed it or not. */
    private static void saveMount(Page page, EntityForm mount) {
        savedId(mount.save());
        FlutterUi.nextFrames(page);
        if (page.getByTestId("form." + FORM).count() > 0) EntityForm.current(page, FORM).back(0);
        EntityList.current(page, "cameraLensMounts").filter("name", "");
    }

    @Test
    @Order(1)
    void aFujiMountOfTheExportOpensWithItsFields(Page page) {
        EntityForm mount = openMount(page, "Fujifilm X", 134);
        assertEquals("Fujifilm X", mount.field("name").value());
        assertEquals("BAYONET", mount.field("kind").value());
        assertEquals("17.7", mount.field("flangeMm").value());
        assertEquals("2012", mount.field("fromYear").value());
        assertTrue(mount.field("defaultFormat").value().startsWith("APS-C"), mount.field("defaultFormat").value());
        assertEquals(1, mount.grid("generations").rowCount("name"), "its generation unknown");
        picture(page, "b2-fuji-mount.png");
        mount.back(0);
    }

    @Test
    @Order(2)
    void leicaRShowsItsRealGenerations(Page page) {
        EntityForm mount = openMount(page, "Leica R", 65);
        assertEquals("1964", mount.field("fromYear").value());
        assertEquals("2009", mount.field("toYear").value());
        assertEquals(6, mount.grid("generations").rowCount("name"));
        picture(page, "b2-mount-generations.png");
        mount.back(0);
    }

    @Test
    @Order(3)
    void theImageFormatsListShowsTheFormats(Page page) {
        EntityList formats = EntityList.open(page, "imageFormats");
        assertEquals(34, formats.total());
    }

    /**
     * AD (lenses.md L18.33, the same fix as BG1): an adapter system with an
     * adapter row, changed to the kind THREAD and saved, still shows its
     * adapters table with the row; the row is removed there and the table
     * is gone on the next opening. Before the fix the table was hidden and
     * the row out of reach. The adapter is made here; the mount gets its
     * kind back at the end. With B2_SCREENSHOTS set, the mount form of the
     * other kind with its adapter is saved as ad-mount-off-adapter-system.png.
     */
    @Test
    @Order(4)
    void aMountChangedAwayFromAdapterSystemKeepsItsAdaptersVisibleUntilTheyAreRemoved(Page page) {
        EntityForm mount = openMount(page, T4, T4_ID);
        page.waitForCondition(() -> tableShown(page));
        EntityForm adapter = mount.grid(TABLE).add("lensAdapterForm");
        adapter.field("cameraMount").choose("M42 (Zeiss Ikon)", "m42");
        adapter.field("note").fill("T4 ring for M42");
        int adapterId = savedId(adapter.save());

        // the kind changes to THREAD and is saved: the table stays with its row
        EntityForm back = EntityForm.current(page, FORM);
        page.waitForCondition(() -> back.grid(TABLE).rowIds("note").contains(String.valueOf(adapterId)));
        FlutterUi.waitForGraphQl(page, "Evaluate", () -> back.field("kind").choose("THREAD"));
        FlutterUi.nextFrames(page);
        assertTrue(tableShown(page), "the adapter keeps the table while the kind changes");
        saveMount(page, back);

        EntityForm moved = openMount(page, T4, T4_ID);
        assertEquals("THREAD", moved.field("kind").value());
        page.waitForCondition(() -> tableShown(page));
        FormGrid adapters = moved.grid(TABLE);
        page.waitForCondition(() -> adapters.rowIds("note").contains(String.valueOf(adapterId)));
        assertEquals(1, adapters.rowCount("note"));
        assertEquals("M42", adapters.cellText(adapterId, "cameraMount.name"));
        for (int i = 0; i < 3; i++) {
            FlutterUi.scrollIntoWindow(adapters.cell(adapterId, "note"), page.getByTestId("form." + FORM));
        }
        picture(page, "ad-mount-off-adapter-system.png");

        // the row is removed: the table disappears at once (LB5, gridElement.md G9.8.3),
        // and it stays gone on the next opening
        String body = adapters.deleteRow(adapterId);
        assertFalse(body.contains("\"errors\""), body);
        page.waitForCondition(() -> !tableShown(page));
        assertFalse(tableShown(page), "no adapters and not an adapter system: hidden right away");
        moved.back(0);
        EntityList.current(page, "cameraLensMounts").filter("name", "");
        EntityForm empty = openMount(page, T4, T4_ID);
        FlutterUi.nextFrames(page);
        assertFalse(tableShown(page), "no adapters and not an adapter system: hidden");
        for (int i = 0; i < 3; i++) {
            FlutterUi.scrollIntoWindow(empty.grid("generations").grid(), page.getByTestId("form." + FORM));
        }
        picture(page, "ad-mount-no-adapters-hidden.png");

        // the mount gets its kind back
        FlutterUi.waitForGraphQl(page, "Evaluate", () -> empty.field("kind").choose("ADAPTER_SYSTEM"));
        FlutterUi.nextFrames(page);
        page.waitForCondition(() -> tableShown(page));
        saveMount(page, empty);
    }
}

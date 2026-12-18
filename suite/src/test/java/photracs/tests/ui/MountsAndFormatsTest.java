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

import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Real mounts, generations and image formats (lens model update B2, V0045 /
 * V0046; lenses.md L18.6, L18.19): the mount form of a Fuji mount new in B2
 * and of Leica R with its real generation list, and the Image Formats list.
 * Facts from the snapshot (V0045): mount 134 "Fujifilm X", BAYONET, flange
 * 17.7, from 2012, default format APS-C; mount 65 "Leica R" with the
 * generations 1-cam, 2-cam, 3-cam, R-only, ROM and unknown. With the
 * environment variable B2_SCREENSHOTS set to a folder, both mount forms are
 * also saved as pictures there.
 */
@UiTest
@Order(115)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class MountsAndFormatsTest {

    private static final String FORM = "cameraLensMount";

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
}

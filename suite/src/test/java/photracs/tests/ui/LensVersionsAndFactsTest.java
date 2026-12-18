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

import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Versions, lenses and lens facts (lens model update B3, V0051 / V0052;
 * lenses.md L18.5, L18.14, L18.25): a model with its three versions, a
 * version form with its facts, filter system, hood and price when new, a
 * lens form with aperture mechanism, focus drive and notes, and the lists of
 * the group "Master data". Facts from the snapshot (V0051): model 2361
 * "Elmarit-R 35 mm f/2,8" with the versions 2361 "I", 9184 "II", 9185
 * "III"; version 2124 of "Canon EF 100–200 mm f/4.5A" (weight 520 g,
 * smallest aperture 32, hood ET-62, filter row 243 "Screw-in 58 mm", price
 * row 15 32900 JPY 1988); lens 6394 of "Nikkor 45 mm f/2.8 P" (AUTOMATIC,
 * "Manual helicoid", notes 1154 "chrome" and 1155 "black"). With the
 * environment variable B3_SCREENSHOTS set to a folder, the forms are also
 * saved as pictures.
 */
@UiTest
@Order(118)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LensVersionsAndFactsTest {

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    private static void picture(Page page, String name) {
        String folder = System.getenv("B3_SCREENSHOTS");
        if (folder == null || folder.isBlank()) return;
        page.screenshot(new Page.ScreenshotOptions().setPath(Paths.get(folder, name)));
    }

    @Test
    @Order(1)
    void aModelShowsItsVersions(Page page) {
        EntityList models = EntityList.open(page, "lensModels");
        models.filter("name", "Elmarit-R 35 mm");
        EntityForm model = models.edit(2361, "lensModelForm");
        FormGrid versions = model.grid("versions");
        FlutterUi.scrollIntoWindow(versions.cell(9185, "name"), versions.grid());
        assertEquals(3, versions.rowCount("name"));
        assertEquals("I", versions.cellText(2361, "name"));
        assertEquals("III", versions.cellText(9185, "name"));
        picture(page, "b3-model-versions.png");
        model.back(0);
        EntityList.current(page, "lensModels").filter("name", "");
    }

    @Test
    @Order(2)
    void aVersionShowsItsFactsFilterHoodAndPrice(Page page) {
        EntityList models = EntityList.open(page, "lensModels");
        models.filter("name", "Canon EF 100–200 mm");
        EntityForm model = models.edit(2124, "lensModelForm");
        EntityForm version = model.grid("versions").edit(2124, "lensVersionForm");
        assertEquals("520", version.field("weightG").value().replace(".0", ""));
        assertEquals("ET-62", version.field("hood").value());
        FlutterUi.scrollIntoWindow(version.field("smallestAperture").locator(), version.field("hood").locator());
        assertEquals("32", version.field("smallestAperture").value().replace(".0", ""));
        picture(page, "b3-version-facts.png");
        FormGrid filters = version.grid("filters");
        FlutterUi.scrollIntoWindow(filters.cell(243, "filterSystem.name"), filters.grid());
        assertEquals("Screw-in 58 mm", filters.cellText(243, "filterSystem.name"));
        FormGrid prices = version.grid("pricesNew");
        FlutterUi.scrollIntoWindow(prices.cell(15, "currency"), prices.grid());
        assertEquals("JPY", prices.cellText(15, "currency"));
        assertEquals("1988", prices.cellText(15, "year"));
        picture(page, "b3-version-filters-prices.png");
        version.back(0);
        EntityList.current(page, "lensModels").filter("name", "");
    }

    @Test
    @Order(3)
    void aLensShowsMechanismFocusDriveAndNotes(Page page) {
        EntityList lenses = EntityList.open(page, "lenses");
        lenses.filter("version.model.name", "Nikkor 45 mm f/2.8 P");
        EntityForm lens = lenses.edit(6394, "lensForm");
        FlutterUi.scrollIntoWindow(lens.field("focusDrive").locator(), lens.field("mountCertainty").locator());
        assertEquals("AUTOMATIC", lens.field("apertureMechanism").value());
        assertEquals("Manual helicoid", lens.field("focusDrive").value());
        FormGrid notes = lens.grid("notes");
        FlutterUi.scrollIntoWindow(notes.cell(1155, "text"), notes.grid());
        assertEquals(2, notes.rowCount("text"));
        assertEquals("black", notes.cellText(1155, "text"));
        assertEquals("FINISH", notes.cellText(1155, "kind"));
        picture(page, "b3-lens-facts.png");
        lens.back(0);
        EntityList.current(page, "lenses").filter("version.model.name", "");
    }

    @Test
    @Order(4)
    void theMasterDataListsShowFilterSystemsHoodsAndFocusDrives(Page page) {
        EntityList drives = EntityList.open(page, "focusDrives");
        assertEquals(8, drives.total());
        EntityList filters = EntityList.open(page, "filterSystems");
        assertEquals(81, filters.total());
        picture(page, "b3-master-data-filter-systems.png");
        assertTrue(EntityList.open(page, "lensHoods").total() > 1000);
    }
}

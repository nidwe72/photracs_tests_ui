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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Shutter screens (lens model update A4b, V0037; lenses.md L18.8, L18.19):
 * the option table on the lens form, shown only for a lens on a mount of
 * kind SHUTTER; an option is added there and deleted again; the Shutters
 * list in "Mounts and shutters" with its sizes table; the shutter-producer
 * role on the company form. Facts from the snapshot (V0036): lens 535
 * "Agfa-Anastigmat (Agfa Standard)" on the mount "Shutter (leaf shutter)"
 * with option 1 to the size "unknown" of the shutter "unknown", whose
 * producer is the company "unknown"; lens 193 "A. Schacht
 * Edixa-M-Travenar-A 1:2,8/50 mm (M42)" on M42.
 */
@UiTest
@Order(112)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ShutterScreensTest {

    private static final String FORM = "lensForm";
    private static final String TABLE = "shutterOptions";
    private static final int SHUTTER_LENS = 535;
    private static final int M42_LENS = 193;

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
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
        option.field("size").choose("unknown · unknown");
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
        EntityForm lens = openLens(page, "Agfa-Anastigmat (Agfa Standard)", SHUTTER_LENS);
        page.waitForCondition(() -> tableShown(page));
        FlutterUi.waitForGraphQl(page, "Evaluate", () -> lens.field("mount").choose("M42 (Zeiss Ikon)", "m42"));
        FlutterUi.nextFrames(page);
        page.waitForCondition(() -> !tableShown(page));
        lens.discard();
        EntityList.current(page, "lenses").filter("version.model.name", "");

        EntityForm m42 = openLens(page, "Edixa-M-Travenar-A 1:2,8/50 mm", M42_LENS);
        page.getByTestId("field." + FORM + ".mountCertainty").waitFor();
        assertFalse(tableShown(page), "no option table for a lens on M42");
        m42.back(0);
        EntityList.current(page, "lenses").filter("version.model.name", "");
    }

    @Test
    @Order(3)
    void theShuttersListShowsTheUnknownShutterWithItsSize(Page page) {
        EntityList shutters = EntityList.open(page, "lensShutters");
        assertEquals(1, shutters.total());
        String id = shutters.rowIds("fromYear").get(0); // not "name": producer.company.name ends with it too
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

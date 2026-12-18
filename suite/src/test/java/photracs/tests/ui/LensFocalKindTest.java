package photracs.tests.ui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.microsoft.playwright.Page;
import cyrodracs.testkit.EntityForm;
import cyrodracs.testkit.EntityList;
import cyrodracs.testkit.Field;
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
 * Focal kind, focal and apertures on the lens form (lens model update A3b-2,
 * V0033; before LensModelFocalKindTest on the lens model form of V0019, CW51A
 * W8): focal kind as a radio, focal and largest apertures as numbers, "to"
 * only for VARIOFOCAL and RANGE, kept through a switch of the kind (the
 * chain over the read-only company). Facts from the snapshot: lens 233 of
 * model 202 "Sony Carl Zeiss Vario-Sonnar T* 24–70 mm f/2,8 ZA SSM" is a
 * VARIOFOCAL 24–70, f/2.8–2.8, producer Sony. The lenses created here (model
 * "Telastan 2000 mm f/10" on M42) are deleted again; 233 is left unsaved.
 */
@UiTest
@Order(110)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LensFocalKindTest {

    private static final String FORM = "lensForm";
    private static final String MODEL = "Telastan 2000 mm f/10";
    /** The Telastan's model and its one version (V0030) in the snapshot. */
    private static final int MODEL_ID = 6723;
    private static final int VERSION_ID = 6723;

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    private static boolean shown(Page page, String element) {
        return page.getByTestId("field." + FORM + "." + element).count() > 0;
    }

    private static void chooseKind(Page page, EntityForm form, String kind) {
        FlutterUi.waitForGraphQl(page, "Evaluate", () -> form.field("focalKind").choose(kind));
        FlutterUi.nextFrames(page);
    }

    @Test
    @Order(1)
    void switchingTheFocalKindBackAndForthKeepsFocalTo70(Page page) {
        EntityList lenses = EntityList.open(page, "lenses");
        lenses.filter("version.model.name", "Vario-Sonnar T* 24–70 mm f/2,8 ZA SSM");
        String[] code = new String[1];
        FlutterUi.waitForGraphQl(page, "CheckDataForm", () -> code[0] = lenses.edit(233, FORM).code());
        EntityForm form = EntityForm.current(page, code[0]);
        assertEquals("Sony", form.field("company").value());
        assertTrue(form.field("company").isLocked(), "the read-only element of the chain (N5)");
        assertEquals(List.of("UNIFOCAL", "VARIOFOCAL", "RANGE", "UNKNOWN"), form.field("focalKind").radioTexts());
        assertEquals("VARIOFOCAL", form.field("focalKind").value());
        assertEquals("24", form.field("focalFrom").value());
        assertEquals("70", form.field("focalTo").value());
        assertEquals("2.8", form.field("apertureFrom").value());
        assertEquals("2.8", form.field("apertureTo").value());

        chooseKind(page, form, "UNIFOCAL");
        page.waitForCondition(() -> !shown(page, "focalTo") && !shown(page, "apertureTo"));
        assertEquals("Sony", form.field("company").value(), "the read-only relay keeps its value (LB2)");
        chooseKind(page, form, "VARIOFOCAL");
        page.waitForCondition(() -> shown(page, "focalTo") && shown(page, "apertureTo"));
        assertEquals("Sony", form.field("company").value(), "the read-only relay keeps its value (LB2)");
        assertEquals("70", form.field("focalTo").value(), "the value survives the round trip (R4-2)");
        assertEquals("2.8", form.field("apertureTo").value());

        // the decided message (N10, mock-up A)
        Field to = form.field("focalTo");
        to.fill("20");
        form.field("focalFrom").focusAndWaitForCheck();
        assertEquals("Must not be before focalFrom.", to.message());
        form.saveBlocked();
        form.discard();
        EntityList.current(page, "lenses").filter("version.model.name", "");
    }

    private static int savedId(String body) {
        JsonObject result = JsonParser.parseString(body).getAsJsonObject()
                .getAsJsonObject("data").getAsJsonObject("saveDataFormData");
        assertTrue(result.get("success").getAsBoolean(), body);
        return result.getAsJsonObject("data").get("entityId").getAsInt();
    }

    /**
     * A new lens of the Telastan on M42, added in its version's lens table
     * (lens model update A3c-2, V0035, VS: the lenses list has no "+").
     */
    private static EntityForm newLens(Page page, String kind) {
        EntityList models = EntityList.open(page, "lensModels");
        models.filter("name", MODEL);
        EntityForm model = models.edit(MODEL_ID, "lensModelForm");
        EntityForm version = model.grid("versions").edit(VERSION_ID, "lensVersionForm");
        EntityForm form = version.grid("lenses").add(FORM);
        form.field("mount").choose("M42 (Zeiss Ikon)", "m42");
        form.field("generation").choose("unknown");
        chooseKind(page, form, kind);
        return form;
    }

    /**
     * The mandatory fields below the focal block, chosen after the focal numbers: the form is filled top
     * to bottom, since the dating block of B1 (V0043) made it longer than the window and a field above
     * the scrolled part is not reached again.
     */
    private static void restOfTheLens(EntityForm form) {
        form.field("applicationArea").choose("CAMERA");
        form.field("datingCertainty").choose("UNKNOWN"); // mandatory since V0043 (B1)
        form.field("mountCertainty").choose("PROBABLE");
        form.field("apertureMechanism").choose("UNKNOWN"); // mandatory since V0052 (B3)
    }

    private static void deleteAgain(Page page, int id) {
        EntityList lenses = EntityList.current(page, "lenses");
        lenses.filter("version.model.name", MODEL);
        lenses.delete(id);
        lenses.filter("version.model.name", "");
    }

    @Test
    @Order(2)
    void aZoomIsCreatedWithBothNumbers(Page page) {
        EntityForm form = newLens(page, "VARIOFOCAL");
        page.waitForCondition(() -> shown(page, "focalTo"));
        form.field("focalFrom").fill("24");
        form.field("focalTo").fill("70");
        form.field("apertureFrom").fill("2.8");
        form.field("apertureTo").fill("4");
        restOfTheLens(form);
        int id = savedId(form.save());

        EntityForm.current(page, "lensVersionForm").back(0);
        EntityList.current(page, "lensModels").filter("name", "");
        EntityList lenses = EntityList.open(page, "lenses");
        lenses.filter("version.model.name", MODEL);
        assertEquals("VARIOFOCAL", lenses.cellText(id, "focalKind"));
        assertEquals("24", lenses.cellText(id, "focalMin"));
        assertEquals("70", lenses.cellText(id, "focalMax"));
        assertEquals("4", lenses.cellText(id, "largestApertureTele"));
        deleteAgain(page, id);
    }

    @Test
    @Order(3)
    void aPrimeHasNoToFields(Page page) {
        EntityForm form = newLens(page, "UNIFOCAL");
        page.waitForCondition(() -> !shown(page, "focalTo") && !shown(page, "apertureTo"));
        form.field("focalFrom").fill("50");
        form.field("apertureFrom").fill("1.4");
        restOfTheLens(form);
        int id = savedId(form.save());

        EntityForm.current(page, "lensVersionForm").back(0);
        EntityList.current(page, "lensModels").filter("name", "");
        EntityList lenses = EntityList.open(page, "lenses");
        lenses.filter("version.model.name", MODEL);
        assertEquals("50", lenses.cellText(id, "focalMin"));
        assertEquals("", lenses.cellText(id, "focalMax"));
        assertEquals("1.4", lenses.cellText(id, "largestApertureWide"));
        deleteAgain(page, id);
    }
}

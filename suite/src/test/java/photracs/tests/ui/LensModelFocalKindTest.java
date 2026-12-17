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
 * The lens model form after V0018/V0019 (CW51A W8, lenses.md L17.8, the
 * approved W4 mock-ups): focal kind as a radio, focal and aperture as
 * numbers, "to" only for VARIOFOCAL and RANGE. Facts from the snapshot:
 * model 202 "Sony Carl Zeiss Vario-Sonnar T* 24–70 mm f/2,8 ZA SSM" is a
 * VARIOFOCAL 24–70, f/2.8–2.8, 17 elements in 13 groups, producer Sony.
 * The records created here are deleted again; 202 is left unsaved.
 */
@UiTest
@Order(110)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LensModelFocalKindTest {

    private static final String FORM = "lensModelForm";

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
        EntityList models = EntityList.open(page, "lensModels");
        models.filter("name", "Vario-Sonnar T* 24–70 mm f/2,8 ZA SSM");
        String[] code = new String[1];
        FlutterUi.waitForGraphQl(page, "CheckDataForm", () -> code[0] = models.edit(202, FORM).code());
        EntityForm form = EntityForm.current(page, code[0]);
        assertEquals("Sony", form.field("company").value());
        assertTrue(form.field("company").isLocked(), "the read-only element of the chain (N5)");
        assertEquals(List.of("UNIFOCAL", "VARIOFOCAL", "RANGE", "UNKNOWN"), form.field("focalKind").radioTexts());
        assertEquals("VARIOFOCAL", form.field("focalKind").value());
        assertEquals("24", form.field("focalFrom").value());
        assertEquals("70", form.field("focalTo").value());
        assertEquals("2.8", form.field("apertureTo").value());
        assertEquals("17", form.field("elements").value());
        assertEquals("13", form.field("groups").value());

        chooseKind(page, form, "UNIFOCAL");
        page.waitForCondition(() -> !shown(page, "focalTo") && !shown(page, "apertureTo"));
        chooseKind(page, form, "VARIOFOCAL");
        page.waitForCondition(() -> shown(page, "focalTo") && shown(page, "apertureTo"));
        assertEquals("70", form.field("focalTo").value(), "the value survives the round trip (R4-2)");
        assertEquals("2.8", form.field("apertureTo").value());

        // the decided message (N10, mock-up A)
        Field to = form.field("focalTo");
        to.fill("20");
        form.field("name").focusAndWaitForCheck();
        assertEquals("Must not be before focalFrom.", to.message());
        form.saveBlocked();
        form.discard();
    }

    private static int savedId(String body) {
        JsonObject result = JsonParser.parseString(body).getAsJsonObject()
                .getAsJsonObject("data").getAsJsonObject("saveDataFormData");
        assertTrue(result.get("success").getAsBoolean(), body);
        return result.getAsJsonObject("data").get("entityId").getAsInt();
    }

    private static EntityForm newModel(Page page, String name, String kind) {
        EntityList models = EntityList.open(page, "lensModels");
        EntityForm form = models.add(FORM);
        form.field("producer").choose("7Artisans");
        form.field("name").fill(name);
        chooseKind(page, form, kind);
        form.field("datingCertainty").choose("UNKNOWN"); // mandatory since V0028 (A2c); a new form starts empty
        return form;
    }

    @Test
    @Order(2)
    void aZoomIsCreatedWithBothNumbers(Page page) {
        String name = "e2e W8 zoom 24–70";
        EntityForm form = newModel(page, name, "VARIOFOCAL");
        page.waitForCondition(() -> shown(page, "focalTo"));
        form.field("focalFrom").fill("24");
        form.field("focalTo").fill("70");
        form.field("apertureFrom").fill("2.8");
        form.field("apertureTo").fill("4");
        form.field("note").fill("e2e");
        int id = savedId(form.save());

        EntityList models = EntityList.current(page, "lensModels");
        models.filter("name", name);
        assertEquals("24", models.cellText(id, "focalMin"));
        assertEquals("70", models.cellText(id, "focalMax"));
        assertEquals("4", models.cellText(id, "apertureMax"));
        assertEquals("e2e", models.cellText(id, "note"));
        models.delete(id);
        models.filter("name", "");
    }

    @Test
    @Order(3)
    void aPrimeHasNoToFields(Page page) {
        String name = "e2e W8 prime 50";
        EntityForm form = newModel(page, name, "UNIFOCAL");
        page.waitForCondition(() -> !shown(page, "focalTo") && !shown(page, "apertureTo"));
        form.field("focalFrom").fill("50");
        form.field("apertureFrom").fill("1.4");
        int id = savedId(form.save());

        EntityList models = EntityList.current(page, "lensModels");
        models.filter("name", name);
        assertEquals("50", models.cellText(id, "focalMin"));
        assertEquals("", models.cellText(id, "focalMax"));
        assertEquals("1.4", models.cellText(id, "apertureMin"));
        models.delete(id);
        models.filter("name", "");
    }
}

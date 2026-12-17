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

/**
 * The lens configuration of phase L4a (migration V0013, lenses.md L6.1,
 * L13): the model form with its lens table and the company form with its
 * three tables. Facts from the lens data in the snapshot: model 65
 * "7Artisans AF 10 mm f/2,5" has the lenses 65 (L-Mount …), 66 (Nikon Z),
 * 67 (Sony E); company 156 Leitz, founded 1849, has 5 names, one camera
 * role and one lens role. Lens 66 (Nikon Z) is SURE (CERTAIN before V0026). The enum fields
 * kind and mountCertainty are dropdowns since V0015 (CW51A W3); the values
 * changed here are set back. Since V0025 (lens model update A1b) the lens
 * form has the mandatory application area and the mount form the kind,
 * flange and years (mount 1 M42: THREAD, 45.46 mm, from 1949). Since V0026
 * (A2a) mountCertainty is a mandatory dropdown over Certainty.
 */
@UiTest
@Order(7)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LensFormsTest {

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    @Test
    @Order(1)
    void theModelFormShowsItsFieldsAndItsLensesSortedByMount(Page page) {
        EntityList models = EntityList.open(page, "lensModels");
        models.filter("name", "7Artisans AF 10 mm");
        EntityForm form = models.edit(65, "lensModelForm");
        assertEquals("7Artisans AF 10 mm f/2,5", form.field("name").value());
        assertEquals("7Artisans", form.field("producer").value());
        assertEquals("FISHEYE", form.field("kind").value());
        assertFalse(form.field("kind").isLocked(), "the enum is an editable dropdown (V0015)");
        FormGrid lenses = form.grid("lenses");
        assertEquals(List.of("65", "66", "67"), lenses.rowIds("mount").stream().sorted().toList());
        assertEquals("Sony E", lenses.cellText(67, "mount"));
        assertFalse(lenses.hasAdd(), "a read-only overview through version.model since A3c-2 (V0035, IL)");
        form.back(0);
    }

    @Test
    @Order(2)
    void theKindIsChosenFromTheEnumValuesAndSaved(Page page) {
        EntityList models = EntityList.open(page, "lensModels");
        models.filter("name", "7Artisans AF 10 mm");
        EntityForm form = models.edit(65, "lensModelForm");
        assertEquals(List.of("NORMAL", "WIDE", "TELE", "ZOOM", "MACRO", "FISHEYE", "MIRROR", "CONVERTER",
                "ENLARGER", "SPECIAL", "OTHER"), form.field("kind").optionTexts());
        form.field("kind").choose("WIDE");
        String body = form.save();
        assertFalse(body.contains("\"errors\""), body);
        form = EntityList.current(page, "lensModels").edit(65, "lensModelForm");
        assertEquals("WIDE", form.field("kind").value(), "stored after reopening");
        form.field("kind").choose("FISHEYE");
        form.save();
        EntityList.current(page, "lensModels").filter("name", "");
    }

    @Test
    @Order(3)
    void theMountCertaintyIsChosenFromTheEnumValuesAndSaved(Page page) {
        EntityList lenses = EntityList.open(page, "lenses");
        lenses.filter("version.model.name", "7Artisans AF 10 mm");
        EntityForm form = lenses.edit(66, "lensForm");
        assertEquals("SURE", form.field("mountCertainty").value());
        assertEquals(List.of("SURE", "PROBABLE", "GUESSED", "UNKNOWN"), form.field("mountCertainty").optionTexts());
        form.field("mountCertainty").choose("GUESSED");
        String body = form.save();
        assertFalse(body.contains("\"errors\""), body);
        form = EntityList.current(page, "lenses").edit(66, "lensForm");
        assertEquals("GUESSED", form.field("mountCertainty").value(), "stored after reopening");
        form.field("mountCertainty").choose("SURE");
        form.save();
        EntityList.current(page, "lenses").filter("version.model.name", "");
    }

    /** A1b (V0025, lenses.md L18.19): the lens form's application area is a mandatory enum dropdown. */
    @Test
    @Order(4)
    void theApplicationAreaIsChosenFromTheEnumValuesAndSaved(Page page) {
        EntityList lenses = EntityList.open(page, "lenses");
        lenses.filter("version.model.name", "7Artisans AF 10 mm");
        EntityForm form = lenses.edit(66, "lensForm");
        assertEquals("CAMERA", form.field("applicationArea").value());
        assertEquals(List.of("CAMERA", "ENLARGER", "CINE", "PROJECTION"), form.field("applicationArea").optionTexts());
        form.field("applicationArea").choose("ENLARGER");
        String body = form.save();
        assertFalse(body.contains("\"errors\""), body);
        form = EntityList.current(page, "lenses").edit(66, "lensForm");
        assertEquals("ENLARGER", form.field("applicationArea").value(), "stored after reopening");
        form.field("applicationArea").choose("CAMERA");
        form.save();
        EntityList.current(page, "lenses").filter("version.model.name", "");
    }

    /** A1b (V0025): the mount form shows kind, flange and years; the kind is an enum dropdown. */
    @Test
    @Order(5)
    void theMountKindIsChosenFromTheEnumValuesAndSaved(Page page) {
        EntityList mounts = EntityList.open(page, "cameraLensMounts");
        mounts.filter("name", "M42");
        EntityForm form = mounts.edit(1, "cameraLensMount");
        assertEquals("THREAD", form.field("kind").value());
        assertEquals("45.46", form.field("flangeMm").value());
        assertEquals("1949", form.field("fromYear").value());
        assertEquals(List.of("BAYONET", "THREAD", "BARREL", "SHUTTER", "ATTACHMENT", "FIXED", "UNKNOWN",
                "ADAPTER_SYSTEM"), form.field("kind").optionTexts());
        form.field("kind").choose("BAYONET");
        String body = form.save();
        assertFalse(body.contains("\"errors\""), body);
        form = EntityList.current(page, "cameraLensMounts").edit(1, "cameraLensMount");
        assertEquals("BAYONET", form.field("kind").value(), "stored after reopening");
        form.field("kind").choose("THREAD");
        form.save();
        EntityList.current(page, "cameraLensMounts").filter("name", "");
    }

    @Test
    @Order(6)
    void theCompanyFormShowsItsNamesAndRoles(Page page) {
        EntityList companies = EntityList.open(page, "companies");
        companies.filter("name", "Leitz");
        EntityForm form = companies.edit(156, "companyForm");
        assertEquals("Leitz", form.field("name").value());
        assertEquals("1849", form.field("foundedYear").value());
        assertEquals(5, form.grid("names").rowCount("name"));
        assertEquals(1, form.grid("cameraRoles").rowCount("fromYear"));
        assertEquals(1, form.grid("lensRoles").rowCount("fromYear"));
        form.back(0);
    }
}

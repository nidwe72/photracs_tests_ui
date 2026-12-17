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
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * A SELECT and a RADIO_GROUP bound to an enum offer the enum's constants
 * (dataForms.md, "Options of SELECT and RADIO_GROUP from an enum
 * binding"), on the test forms of snapshot/test-config.sql: the
 * RADIO_GROUP e2eCertainty (CameraLens.mountCertainty, list E2E Lenses)
 * and the SELECT e2eSegment (Camera.photoEquipmentMarketSegment, list E2E
 * Fields). Facts from the snapshot: lens 67 (7Artisans AF 10 mm, Sony E)
 * is SURE (CERTAIN before V0026); camera 214 Nikon F2S has no segment. The changed lens is
 * set back at the end.
 */
@UiTest
@Order(105)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EnumOptionsTest {

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    @Test
    @Order(1)
    void aRadioGroupBoundToAnEnumShowsItsValuesAndSavesTheChoice(Page page) {
        EntityList lenses = EntityList.open(page, "e2eLensesList");
        lenses.filter("version.model.name", "7Artisans AF 10 mm");
        EntityForm form = lenses.edit(67, "e2eLensFields");
        assertEquals(List.of("SURE", "PROBABLE", "GUESSED", "UNKNOWN"), form.field("e2eCertainty").radioTexts());
        assertEquals("SURE", form.field("e2eCertainty").value());

        form.field("e2eCertainty").choose("PROBABLE");
        String body = form.save();
        assertFalse(body.contains("\"errors\""), body);
        lenses = EntityList.current(page, "e2eLensesList");
        form = lenses.edit(67, "e2eLensFields");
        assertEquals("PROBABLE", form.field("e2eCertainty").value(), "stored after reopening");

        form.field("e2eCertainty").choose("SURE");
        form.save();
        EntityList.current(page, "e2eLensesList").filter("version.model.name", "");
    }

    @Test
    @Order(2)
    void aSelectBoundToAnEnumListsItsValues(Page page) {
        EntityList cameras = EntityList.open(page, "e2eFieldsList");
        cameras.filter("name", "Nikon F2S");
        EntityForm form = cameras.edit(214, "e2eFields");
        assertEquals(List.of("ENTRY_LEVEL", "ENTHUSIAST", "PROSUMER", "PROFESSIONAL"),
                form.field("e2eSegment").optionTexts());
        form.back(0);
        EntityList.current(page, "e2eFieldsList").filter("name", "");
    }
}

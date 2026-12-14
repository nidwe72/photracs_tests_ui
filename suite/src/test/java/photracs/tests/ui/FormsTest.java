package photracs.tests.ui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import cyrodracs.testkit.EntityForm;
import cyrodracs.testkit.EntityList;
import cyrodracs.testkit.FlutterUi;
import cyrodracs.testkit.FormGrid;
import cyrodracs.testkit.TestIds;
import cyrodracs.testkit.UiTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Smoke flows 5–6 (testing.md T7): a form shows the stored values; a form
 * with a GRID element shows its rows. Facts from the snapshot: camera 214
 * "Nikon F2S" (Nikon, 1973-01); producer 7 Pentax with the lens mount
 * assignments 2 (M42) and 5 (Pentax K).
 */
@UiTest
@Order(4)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class FormsTest {

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    @Test
    @Order(1)
    void cameraFormShowsStoredValues(Page page) {
        EntityList cameras = EntityList.open(page, "cameras");
        cameras.filter("name", "Nikon F2S");
        EntityForm form = cameras.edit(214, "camera");
        assertEquals("Nikon F2S", form.field("name").value());
        assertTrue(form.field("cameraProducer").value().startsWith("Nikon"),
                "producer shown: " + form.field("cameraProducer").value());
        assertEquals("1973-01", form.field("releaseYear").value());
        form.back(0);
    }

    @Test
    @Order(2)
    void producerFormShowsItsLensMounts(Page page) {
        EntityForm form = EntityList.open(page, "cameraProducers").edit(7, "cameraProducer");
        assertEquals("Pentax", form.field("company").value(), "the company select shows the name");
        FormGrid mounts = form.grid("lensMountMappings");
        assertTrue(mounts.cellText(2, "cameraLensMount").contains("M42"),
                "row 2: " + mounts.cellText(2, "cameraLensMount"));
        assertTrue(mounts.cellText(5, "cameraLensMount").contains("Pentax K"),
                "row 5: " + mounts.cellText(5, "cameraLensMount"));
        assertEquals(List.of("2", "5"), mounts.rowIds("cameraLensMount").stream().sorted().toList());
        form.back(0);
    }

    /**
     * Test form e2eFields (snapshot/test-config.sql): the dotted field
     * producer.company.foundedYear is shown read-only and follows the
     * producer select at once; changing the producer is an unsaved change.
     * Facts: camera 214's producer Nikon, company founded 1917; Pentax 1919.
     */
    @Test
    @Order(3)
    void dottedFieldIsReadOnlyAndFollowsTheSelect(Page page) {
        EntityList list = EntityList.open(page, "e2eFieldsList");
        list.filter("name", "Nikon F2S");
        EntityForm form = list.edit(214, "e2eFields");
        assertEquals("1917", form.field("e2eProducerFounded").value());
        assertEquals(1, page.getByTestId(TestIds.field("e2eFields", "e2eProducerFounded") + ".locked").count(),
                "lock icon on the dotted field");

        FlutterUi.waitForGraphQl(page, "Evaluate", () -> form.field("e2eProducer").choose("Pentax (1919-Now)"));
        assertEquals("1919", form.field("e2eProducerFounded").value());

        form.back(0);
        Locator discard = page.getByTestId(TestIds.DIALOG_CONFIRM);
        discard.waitFor();
        FlutterUi.click(discard);
        EntityList.current(page, "e2eFieldsList");
    }
}

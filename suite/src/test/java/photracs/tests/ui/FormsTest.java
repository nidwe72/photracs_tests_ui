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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Smoke flows 5–6 (testing.md T7): a form shows the stored values; a form
 * with a GRID element shows its rows. Facts from the snapshot: camera 214
 * "Nikon F2S" (Nikon, 1973-01); producer 7 Pentax with the lens mount
 * assignments 2 (M42) and 5 (K-mount).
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
        assertEquals("Pentax", form.field("name").value());
        FormGrid mounts = form.grid("lensMountMappings");
        assertTrue(mounts.cellText(2, "cameraLensMount").contains("M42"),
                "row 2: " + mounts.cellText(2, "cameraLensMount"));
        assertTrue(mounts.cellText(5, "cameraLensMount").contains("K-mount"),
                "row 5: " + mounts.cellText(5, "cameraLensMount"));
        assertEquals(List.of("2", "5"), mounts.rowIds("cameraLensMount").stream().sorted().toList());
        form.back(0);
    }
}

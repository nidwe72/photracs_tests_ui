package photracs.tests.ui;

import com.microsoft.playwright.Page;
import cyrodracs.testkit.EntityForm;
import cyrodracs.testkit.EntityList;
import cyrodracs.testkit.FlutterUi;
import cyrodracs.testkit.UiTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Smoke flows 7–8 (testing.md T7), the only tests that change data, so
 * they run last: create a camera with a unique name, choose its producer
 * (entity select), save, find it, edit it, reload, delete it. Only the
 * e2e-* record created here is touched.
 */
@UiTest
@Order(100)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class CameraLifecycleTest {

    private final String name = "e2e-" + System.currentTimeMillis();
    private EntityList cameras;
    private String id;

    @BeforeAll
    void openList(Page page) {
        FlutterUi.open(page);
        cameras = EntityList.open(page, "cameras");
    }

    @Test
    @Order(1)
    void create(Page page) {
        int before = cameras.total();
        EntityForm form = cameras.add("camera");
        form.field("name").fill(name);
        form.field("cameraProducer").choose("Mamiya (1940-05-Now)");
        form.save();
        cameras = EntityList.current(page, "cameras");
        cameras.filter("name", name);
        List<String> rows = cameras.rowIds("name");
        assertEquals(1, rows.size(), "rows named " + name + ": " + rows);
        id = rows.get(0);
        assertEquals(name, cameras.cellText(id, "name"));
        assertTrue(cameras.cellText(id, "producer").startsWith("Mamiya"));
        cameras.filter("name", "");
        assertEquals(before + 1, cameras.total());
    }

    @Test
    @Order(2)
    void editNameAndProducer(Page page) {
        cameras.filter("name", name);
        EntityForm form = cameras.edit(id, "camera");
        form.field("name").fill(name + "-edited");
        form.field("cameraProducer").choose("Nikon (1917-07-Now)");
        form.save();
        cameras = EntityList.current(page, "cameras");
        cameras.filter("name", name + "-edited");
        assertEquals(List.of(id), cameras.rowIds("name"));
    }

    @Test
    @Order(3)
    void changesSurviveAReload(Page page) {
        FlutterUi.open(page);
        cameras = EntityList.open(page, "cameras");
        cameras.filter("name", name + "-edited");
        EntityForm form = cameras.edit(id, "camera");
        assertEquals(name + "-edited", form.field("name").value());
        assertTrue(form.field("cameraProducer").value().startsWith("Nikon"),
                "producer after reload: " + form.field("cameraProducer").value());
        form.back(0);
    }

    @Test
    @Order(4)
    void delete(Page page) {
        cameras = EntityList.current(page, "cameras");
        cameras.filter("name", name + "-edited");
        cameras.delete(id);
        assertEquals(0, cameras.total(), "camera still listed after delete");
    }
}

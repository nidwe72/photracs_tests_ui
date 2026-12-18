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

/**
 * Dating details and new models (lens model update B1, V0042 / V0043;
 * lenses.md L18.12, L18.19): the model form shows the export's dating of a
 * photracs model and of a new model. Facts from the snapshot (V0042): model
 * 118 "SMC Pentax-A 135 mm f/2,8" from 1984 circa, GUESSED, with the
 * export's reason; model 7790 "Zonlai Discover 35 mm f/1,8", new in B1,
 * from 2015, PROBABLE. With the environment variable B1_SCREENSHOTS set to a
 * folder, the two forms are also saved as pictures there.
 */
@UiTest
@Order(114)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LensDatingTest {

    private static final String FORM = "lensModelForm";

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    private EntityForm openModel(Page page, String name, int id) {
        EntityList models = EntityList.open(page, "lensModels");
        models.filter("name", name);
        return models.edit(id, FORM);
    }

    private static void picture(Page page, String name) {
        String folder = System.getenv("B1_SCREENSHOTS");
        if (folder == null || folder.isBlank()) return;
        page.screenshot(new Page.ScreenshotOptions().setPath(Paths.get(folder, name)));
    }

    @Test
    @Order(1)
    void aPhotracsModelShowsTheExportsDating(Page page) {
        EntityForm model = openModel(page, "SMC Pentax-A 135 mm f/2,8", 118);
        // read bottom-up, so the picture shows the whole dating block
        assertEquals("The year 1984 is approximate and only set from the start of the A series; thelensdb gives 1983.",
                model.field("datingReason").value());
        assertEquals("GUESSED", model.field("datingCertainty").value());
        assertEquals("1984", model.field("fromLatest").value());
        assertEquals("1984", model.field("fromEarliest").value());
        picture(page, "b1-dated-model.png");
        model.back(0);
    }

    @Test
    @Order(2)
    void aNewModelOfTheExportOpensWithItsDating(Page page) {
        EntityForm model = openModel(page, "Zonlai", 7790);
        assertEquals("Introduction year given only by thelensdb.", model.field("datingReason").value());
        assertEquals("PROBABLE", model.field("datingCertainty").value());
        assertEquals("2015", model.field("fromEarliest").value());
        assertEquals("Zonlai Discover 35 mm f/1,8", model.field("name").value());
        picture(page, "b1-new-model.png");
        model.back(0);
    }
}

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

/**
 * Constructions, construction types and patents (lens model update B8,
 * V0056 – V0058; lenses.md L18.10, L18.19 B8, L18.32 NH): the model form shows
 * its counts read-only through its constructions; the construction form with
 * its type, features, patents and the models using it; the patent form.
 * Facts from the snapshot (V0056): model 284 "AF DC-Nikkor 135 mm f/2" with
 * link 1 to construction 1 (7 / 6, OWN_DESIGN); construction 551
 * "jps61212814a" (Zoom, 14 / 11, ASPHERICAL as feature link 297, patent link
 * 532 to JP S61212814A example 1, model links 654 and 655); patent 1 CH 314381
 * (Zeiss). With the environment variable B8_SCREENSHOTS set to a folder, the
 * forms are also saved as pictures.
 */
@UiTest
@Order(121)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ConstructionsTest {

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    private static void picture(Page page, String name) {
        String folder = System.getenv("B8_SCREENSHOTS");
        if (folder == null || folder.isBlank()) return;
        page.screenshot(new Page.ScreenshotOptions().setPath(Paths.get(folder, name)));
    }

    @Test
    @Order(1)
    void theModelShowsItsCountsThroughItsConstruction(Page page) {
        EntityList models = EntityList.open(page, "lensModels");
        models.filter("name", "AF DC-Nikkor 135");
        EntityForm model = models.edit(284, "lensModelForm");
        FormGrid cons = model.grid("constructions");
        FlutterUi.scrollIntoWindow(cons.cell(1, "construction.name"), cons.grid());
        assertEquals(1, cons.rowCount("construction.name"));
        assertEquals("af-dc-nikkor-135mm-f2-1990", cons.cellText(1, "construction.name"));
        assertEquals("OWN_DESIGN", cons.cellText(1, "kind"));
        assertEquals("7", cons.cellText(1, "construction.elementCount"));
        assertEquals("6", cons.cellText(1, "construction.groupCount"));
        picture(page, "b8-model-constructions.png");
        model.back(0);
    }

    @Test
    @Order(2)
    void theConstructionFormShowsTypeFeaturesPatentsAndModels(Page page) {
        EntityList list = EntityList.open(page, "constructions");
        list.filter("name", "jps61212814a");
        assertEquals("Zoom", list.cellText(551, "type.name"));
        EntityForm c = list.edit(551, "constructionForm");
        assertEquals("14", c.field("elementCount").value());
        assertEquals("11", c.field("groupCount").value());
        picture(page, "b8-construction-form.png");
        FormGrid features = c.grid("features");
        FlutterUi.scrollIntoWindow(features.cell(297, "feature.name"), features.grid());
        assertEquals("Aspherical", features.cellText(297, "feature.name"));
        FormGrid patents = c.grid("patents");
        FlutterUi.scrollIntoWindow(patents.cell(532, "patent"), patents.grid());
        assertEquals("JP S61212814A", patents.cellText(532, "patent"));
        assertEquals("1", patents.cellText(532, "exampleNumber"));
        FormGrid models = c.grid("models");
        FlutterUi.scrollIntoWindow(models.cell(654, "kind"), models.grid());
        assertEquals(2, models.rowCount("kind"));
        assertEquals(false, models.hasAdd(), "the models using it are read-only");
        picture(page, "b8-construction-tables.png");
        c.back(0);
    }

    @Test
    @Order(3)
    void thePatentForm(Page page) {
        EntityList list = EntityList.open(page, "patents");
        list.filter("number", "314381");
        EntityForm p = list.edit(1, "patentForm");
        assertEquals("CH", p.field("country").value());
        assertEquals("314381", p.field("number").value());
        assertEquals("Zeiss Carl Fa", p.field("assignee").value());
        assertEquals("Guenther Dr Lange; Robert Dr Phil Richter", p.field("inventor").value());
        picture(page, "b8-patent-form.png");
        p.back(0);
    }
}

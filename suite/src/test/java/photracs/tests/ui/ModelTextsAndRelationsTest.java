package photracs.tests.ui;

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

import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Model texts, name list and model relations (lens model update B7, V0047 /
 * V0048; lenses.md L18.4, L18.11, L18.19): the model form of a model with
 * summary, description, note, milestone reason and names, and of a model
 * with a SUCCESSOR relation. Facts from the snapshot (V0047): model 873
 * "Eurygraphe anastigmatique symétrique 1 : 6,8" (Berthiot) with four
 * CATALOGUE names; model 6275 "Summicron-R 50 mm f/2" (1976), relation 300
 * SUCCESSOR of model 6274 (1964), PROBABLE. With the environment variable
 * B7_SCREENSHOTS set to a folder, both forms are also saved as pictures.
 */
@UiTest
@Order(116)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ModelTextsAndRelationsTest {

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
        String folder = System.getenv("B7_SCREENSHOTS");
        if (folder == null || folder.isBlank()) return;
        page.screenshot(new Page.ScreenshotOptions().setPath(Paths.get(folder, name)));
    }

    @Test
    @Order(1)
    void aModelShowsItsSummaryDescriptionNoteAndNames(Page page) {
        EntityForm model = openModel(page, "Eurygraphe anastigmatique", 873);
        assertEquals("Symmetrical Eurygraphe anastigmat of two identical cemented components, each usable alone as a "
                + "landscape lens.", model.field("summary").value());
        assertTrue(model.field("description").value().startsWith("The most important model of the Eurygraphe family"),
                model.field("description").value());
        picture(page, "b7-model-texts.png");
        assertTrue(model.field("note").value().startsWith("Eugène Lacour's own computation"),
                model.field("note").value());
        assertTrue(model.field("milestoneReason").value().startsWith("New basic form"),
                model.field("milestoneReason").value());
        FormGrid names = model.grid("names");
        FlutterUi.scrollIntoWindow(names.cell(48, "name"), names.grid());
        assertEquals(4, names.rowCount("name"));
        assertEquals("Eurygraphe Extra-Rapide symétrique", names.cellText(48, "name"));
        assertEquals("CATALOGUE", names.cellText(48, "kind"));
        assertEquals("1896", names.cellText(48, "fromYear"));
        picture(page, "b7-model-names.png");
        model.back(0);
    }

    @Test
    @Order(2)
    void aModelShowsItsSuccessorRelation(Page page) {
        EntityForm model = openModel(page, "Summicron-R 50 mm f/2", 6275);
        assertTrue(model.field("summary").value().startsWith("Redesigned Summicron standard lens"),
                model.field("summary").value());
        FormGrid relations = model.grid("relations");
        FlutterUi.scrollIntoWindow(relations.cell(300, "kind"), relations.grid());
        assertEquals(1, relations.rowCount("kind"));
        assertEquals("SUCCESSOR", relations.cellText(300, "kind"));
        assertEquals("Summicron-R 50 mm f/2 (1964)", relations.cellText(300, "toModel"));
        assertEquals("PROBABLE", relations.cellText(300, "certainty"));
        picture(page, "b7-model-relation.png");
        model.back(0);
    }

    /**
     * LB6 (V0066, LQ2) and LB3 (V0065): the older Summicron-R 50 (model
     * 6274, 1964) shows relation 300 from its successor 6275 in the
     * read-only table relationsTo; neither that table nor the model's lens
     * list offers "+", edit or delete.
     */
    @Test
    @Order(3)
    void theOlderModelShowsTheRelationToItReadOnly(Page page) {
        EntityForm model = openModel(page, "Summicron-R 50 mm f/2", 6274);
        FormGrid to = model.grid("relationsTo");
        FlutterUi.scrollIntoWindow(to.cell(300, "kind"), to.grid());
        assertEquals(1, to.rowCount("kind"));
        assertEquals("SUCCESSOR", to.cellText(300, "kind"));
        assertTrue(to.cellText(300, "fromModel").startsWith("Summicron-R 50 mm f/2"), to.cellText(300, "fromModel"));
        assertEquals("PROBABLE", to.cellText(300, "certainty"));
        assertFalse(to.hasAdd(), "read-only: no '+'");
        assertEquals(0, page.getByTestId(TestIds.rowAction(FORM + ".relationsTo", 300, "edit")).count());
        assertEquals(0, page.getByTestId(TestIds.rowAction(FORM + ".relationsTo", 300, "delete")).count());
        picture(page, "lb6-model-relations-to.png");

        FormGrid lenses = model.grid("lenses");
        lenses.grid().waitFor();
        page.waitForCondition(() -> lenses.rowIds("version").size() == 2); // the model's two lenses
        assertFalse(lenses.hasAdd(), "the model's lens list: no '+'");
        assertEquals(java.util.List.of(), FlutterUi.idsMatching(page, "grid." + FORM + ".lenses.row.", ".delete"),
                "the model's lens list is read-only (LB3): no delete icon");
        model.back(0);
    }
}

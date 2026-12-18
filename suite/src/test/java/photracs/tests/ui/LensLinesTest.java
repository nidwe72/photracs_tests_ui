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
 * Lens lines (lens model update B10, V0061 / V0062; lenses.md L18.11, L18.19
 * B10): the list Lens Lines in the group Lenses, the line form with its
 * members and, for a GROUP line, its lines; the model form's table of line
 * memberships. Facts from the snapshot (V0061): line LINE_AFI "AF-I" (Nikon,
 * SYSTEM, in the group "F autofocus" LINE_GROUP, from 1992, 6 members); the
 * model MODEL_AFI "AF-I Nikkor ED 300 mm f/2.8D IF" with its membership
 * MEMBER_AFI. With the environment variable B10_SCREENSHOTS set to a folder,
 * the screens are also saved as pictures.
 */
@UiTest
@Order(123)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LensLinesTest {

    private static final int LINE_AFI = 208, LINE_GROUP = 218, MODEL_AFI = 291, MEMBER_AFI = 1195, MEMBER_LINE_ROW = 1195;

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    private static void picture(Page page, String name) {
        String folder = System.getenv("B10_SCREENSHOTS");
        if (folder == null || folder.isBlank()) return;
        page.screenshot(new Page.ScreenshotOptions().setPath(Paths.get(folder, name)));
    }

    @Test
    @Order(1)
    void theLineListAndALineWithItsMembers(Page page) {
        EntityList list = EntityList.open(page, "lensLines");
        list.filter("name", "AF-I");
        assertEquals("Nikon", list.cellText(LINE_AFI, "producer.company.name"));
        assertEquals("SYSTEM", list.cellText(LINE_AFI, "kind"));
        assertEquals("F autofocus", list.cellText(LINE_AFI, "parent.name"));
        picture(page, "b10-line-list.png");
        EntityForm line = list.edit(LINE_AFI, "lensLineForm");
        assertEquals("AF-I", line.field("name").value());
        FormGrid members = line.grid("members");
        FlutterUi.scrollIntoWindow(members.cell(MEMBER_LINE_ROW, "model"), members.grid());
        assertEquals(6, members.rowCount("model"));
        picture(page, "b10-line-form.png");
        line.back(0);
    }

    @Test
    @Order(2)
    void aGroupLineListsItsLines(Page page) {
        EntityList list = EntityList.open(page, "lensLines");
        list.filter("name", "F autofocus");
        EntityForm group = list.edit(LINE_GROUP, "lensLineForm");
        FormGrid lines = group.grid("lines");
        FlutterUi.scrollIntoWindow(lines.cell(LINE_AFI, "name"), lines.grid());
        assertEquals(4, lines.rowCount("name"));
        assertEquals("AF-I", lines.cellText(LINE_AFI, "name"));
        assertEquals(false, lines.hasAdd(), "the lines of a group are read-only");
        picture(page, "b10-group-form.png");
        group.back(0);
    }

    @Test
    @Order(3)
    void theModelShowsItsLines(Page page) {
        EntityList models = EntityList.open(page, "lensModels");
        models.filter("name", "AF-I Nikkor ED 300");
        EntityForm model = models.edit(MODEL_AFI, "lensModelForm");
        FormGrid lines = model.grid("lines");
        FlutterUi.scrollIntoWindow(lines.cell(MEMBER_AFI, "line"), lines.grid());
        assertEquals(1, lines.rowCount("line"));
        assertEquals("AF-I (Nikon)", lines.cellText(MEMBER_AFI, "line"));
        assertEquals("SYSTEM", lines.cellText(MEMBER_AFI, "line.kind"));
        assertEquals("F autofocus", lines.cellText(MEMBER_AFI, "line.parent.name"));
        picture(page, "b10-model-lines.png");
        model.back(0);
    }
}

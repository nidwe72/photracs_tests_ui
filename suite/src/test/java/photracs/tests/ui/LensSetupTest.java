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
 * The lens setup of a construction (lens model update B9, V0059 / V0060;
 * lenses.md L18.10, L18.19 B9): the construction form lists its surfaces and
 * zoom positions; a surface opens with its aspheric coefficients, a zoom
 * position with its gaps. Facts from the snapshot (V0059, copied 1:1 from the
 * knowhowAi patents DB): construction 8 "af-nikkor-28mm-f1.4d-1993", its
 * surface 133 (no. 17, radius -46.473, conic 0.974) with four coefficients;
 * construction 11 "af-p-70-300mm-f4.5-5.6e-ed-vr-2017" with the zoom
 * positions 1–3 (focal 72.1, 100, 292), position 1 with four gaps. With the
 * environment variable B9_SCREENSHOTS set to a folder, the forms are also
 * saved as pictures.
 */
@UiTest
@Order(122)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LensSetupTest {

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    private static void picture(Page page, String name) {
        String folder = System.getenv("B9_SCREENSHOTS");
        if (folder == null || folder.isBlank()) return;
        page.screenshot(new Page.ScreenshotOptions().setPath(Paths.get(folder, name)));
    }

    @Test
    @Order(1)
    void aSurfaceWithItsAsphericCoefficients(Page page) {
        EntityList list = EntityList.open(page, "constructions");
        list.filter("name", "af-nikkor-28mm-f1.4d-1993");
        EntityForm c = list.edit(8, "constructionForm");
        FormGrid surfaces = c.grid("surfaces");
        FlutterUi.scrollIntoWindow(surfaces.cell(133, "radius"), surfaces.grid());
        assertEquals("17", surfaces.cellText(133, "surfaceIndex"));
        assertEquals("-46.473", surfaces.cellText(133, "radius"));
        picture(page, "b9-construction-surfaces.png");
        EntityForm s = surfaces.edit(133, "constructionSurfaceForm");
        assertEquals("17", s.field("surfaceIndex").value());
        assertEquals("-46.473", s.field("radius").value());
        assertEquals("0.974", s.field("conic").value());
        FormGrid coefficients = s.grid("asphericCoefficients");
        FlutterUi.scrollIntoWindow(coefficients.cell(1, "power"), coefficients.grid());
        assertEquals(4, coefficients.rowCount("power"));
        assertEquals("4", coefficients.cellText(1, "power"));
        picture(page, "b9-surface-form.png");
        s.back(1);
        c.back(0);
    }

    @Test
    @Order(2)
    void aZoomPositionWithItsGaps(Page page) {
        EntityList list = EntityList.open(page, "constructions");
        list.filter("name", "af-p-70-300mm-f4.5-5.6e-ed-vr-2017");
        EntityForm c = list.edit(11, "constructionForm");
        FormGrid positions = c.grid("zoomPositions");
        FlutterUi.scrollIntoWindow(positions.cell(3, "focal"), positions.grid());
        assertEquals(3, positions.rowCount("position"));
        assertEquals("72.1", positions.cellText(1, "focal"));
        assertEquals("292", positions.cellText(3, "focal"));
        picture(page, "b9-construction-zoom-positions.png");
        EntityForm p = positions.edit(1, "zoomPositionForm");
        assertEquals("72.1", p.field("focal").value());
        FormGrid gaps = p.grid("gaps");
        FlutterUi.scrollIntoWindow(gaps.cell(1, "distance"), gaps.grid());
        assertEquals(4, gaps.rowCount("distance"));
        assertEquals("6.204", gaps.cellText(1, "distance"));
        picture(page, "b9-zoom-position-form.png");
        p.back(1);
        c.back(0);
    }
}

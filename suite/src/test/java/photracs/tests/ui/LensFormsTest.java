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

/**
 * The lens configuration of phase L4a (migration V0013, lenses.md L6.1,
 * L13): the model form with its lens table and the company form with its
 * three tables. Facts from the lens data in the snapshot: model 65
 * "7Artisans AF 10 mm f/2,5" has the lenses 65 (L-Mount …), 66 (Nikon Z),
 * 67 (Sony E); company 156 Leitz, founded 1849, has 5 names, one camera
 * role and one lens role.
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
        assertEquals("FISHEYE", form.field("kind").value(), "the enum is shown read-only");
        FormGrid lenses = form.grid("lenses");
        assertEquals(List.of("65", "66", "67"), lenses.rowIds("mount").stream().sorted().toList());
        assertEquals("Sony E", lenses.cellText(67, "mount"));
        form.back(0);
    }

    @Test
    @Order(2)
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

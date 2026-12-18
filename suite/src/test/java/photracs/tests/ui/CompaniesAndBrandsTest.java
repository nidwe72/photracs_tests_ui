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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Companies, company relations, brands and builders (lens model update B6,
 * V0049 / V0050; lenses.md L18.9, L18.19): the company form of Vivitar with
 * its relations both ways, the Brands list with Voigtländer and its owners,
 * and the builder of a Voigtländer lens. Facts from the snapshot (V0049):
 * company 299 "Vivitar", relation 285 TAKEOVER with Hanimex 1985 among its
 * five own relations, relation 236 TAKEOVER from Sakar among the two that
 * name it; brand 1 "Voigtländer" with ownerships 1 (Voigtländer OWNER
 * 1756–1972), 2 (Rollei OWNER 1972–1999), 3 (Cosina LICENCE 1999–); model
 * 1668 "Nokton 50 mm f/1.5 Aspherical" with builder 216 Cosina. With the
 * environment variable B6_SCREENSHOTS set to a folder, the forms are also
 * saved as pictures.
 */
@UiTest
@Order(117)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CompaniesAndBrandsTest {

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    private static void picture(Page page, String name) {
        String folder = System.getenv("B6_SCREENSHOTS");
        if (folder == null || folder.isBlank()) return;
        page.screenshot(new Page.ScreenshotOptions().setPath(Paths.get(folder, name)));
    }

    @Test
    @Order(1)
    void aCompanyShowsItsRelationsBothWays(Page page) {
        EntityList companies = EntityList.open(page, "companies");
        companies.filter("name", "Vivitar");
        EntityForm vivitar = companies.edit(299, "companyForm");
        FormGrid relations = vivitar.grid("relations");
        FlutterUi.scrollIntoWindow(relations.cell(285, "kind"), relations.grid());
        assertEquals(5, relations.rowCount("kind"));
        assertEquals("TAKEOVER", relations.cellText(285, "kind"));
        assertEquals("Hanimex", relations.cellText(285, "otherCompany.name"));
        assertEquals("1985", relations.cellText(285, "fromYear"));
        assertEquals("Hanimex Group buys Vivitar", relations.cellText(285, "note"));
        picture(page, "b6-company-vivitar.png");
        FormGrid named = vivitar.grid("relationsTo");
        FlutterUi.scrollIntoWindow(named.cell(236, "kind"), named.grid());
        assertEquals(2, named.rowCount("kind"));
        assertEquals("Sakar International, Edison NJ", named.cellText(236, "company.name"));
        picture(page, "b6-company-vivitar-named-by.png");
        vivitar.back(0);
        EntityList.current(page, "companies").filter("name", "");
    }

    @Test
    @Order(2)
    void theBrandShowsItsOwnersAndLicensee(Page page) {
        EntityList brands = EntityList.open(page, "brands");
        assertEquals(1, brands.total());
        assertEquals("Voigtländer", brands.cellText("1", "name"));
        EntityForm brand = brands.edit(1, "brandForm");
        assertEquals("Voigtländer", brand.field("name").value());
        FormGrid owners = brand.grid("ownerships");
        FlutterUi.scrollIntoWindow(owners.cell(3, "kind"), owners.grid());
        assertEquals(3, owners.rowCount("kind"));
        assertEquals("Rollei", owners.cellText(2, "company.name"));
        assertEquals("OWNER", owners.cellText(2, "kind"));
        assertEquals("1972", owners.cellText(2, "fromYear"));
        assertEquals("1999", owners.cellText(2, "toYear"));
        assertEquals("Cosina", owners.cellText(3, "company.name"));
        assertEquals("LICENCE", owners.cellText(3, "kind"));
        picture(page, "b6-brand-voigtlaender.png");
        brand.back(0);
    }

    @Test
    @Order(3)
    void aVoigtlaenderLensShowsItsBuilder(Page page) {
        EntityList models = EntityList.open(page, "lensModels");
        models.filter("name", "Nokton 50 mm f/1.5");
        EntityForm model = models.edit(1668, "lensModelForm");
        FormGrid builders = model.grid("builders");
        FlutterUi.scrollIntoWindow(builders.cell(216, "company.name"), builders.grid());
        assertEquals(1, builders.rowCount("company.name"));
        assertEquals("Cosina", builders.cellText(216, "company.name"));
        assertEquals("1999", builders.cellText(216, "fromYear"));
        assertTrue(builders.cellText(216, "text").isBlank(), builders.cellText(216, "text"));
        picture(page, "b6-model-builder.png");
        model.back(0);
    }
}

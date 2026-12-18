package photracs.tests.ui;

import com.microsoft.playwright.Page;
import cyrodracs.testkit.EntityForm;
import cyrodracs.testkit.EntityList;
import cyrodracs.testkit.Field;
import cyrodracs.testkit.FlutterUi;
import cyrodracs.testkit.UiTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.time.Year;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The photo app's year fields after migration V0017 (CW51A W7): year
 * pickers with validity rules, year 1700 .. next year and a "to" year not
 * before its "from" year. Facts from the snapshot: company 156 Leitz,
 * founded 1849, not closed; lens model 65 "7Artisans AF 10 mm f/2,5",
 * from earliest 2026, no to years (the dating block of lens model update
 * A2c replaced year and yearTo). Nothing is saved: every test leaves its form with
 * Discard.
 */
@UiTest
@Order(109)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class YearFieldsTest {

    private static final String RANGE = "Year must be between 1700 and " + (Year.now().getValue() + 1) + ".";

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    @Test
    @Order(1)
    void aWrongCompanyYearShowsItsMessageAndSaveIsRefused(Page page) {
        EntityList companies = EntityList.open(page, "companies");
        companies.filter("name", "Leitz");
        String[] code = new String[1];
        // Opening a stored record runs one check; Leitz passes every rule
        FlutterUi.waitForGraphQl(page, "CheckDataForm", () -> code[0] = companies.edit(156, "companyForm").code());
        EntityForm form = EntityForm.current(page, code[0]);
        Field founded = form.field("foundedYear");
        Field closed = form.field("closedYear");
        Field name = form.field("name");
        assertEquals("1849", founded.value());
        assertEquals("", founded.message());

        // a year picker: ▲ steps one year and is checked
        FlutterUi.waitForGraphQl(page, "CheckDataForm", () -> founded.stepYear(1));
        assertEquals("1850", founded.value());
        assertEquals("", founded.message());

        founded.fill("1650");
        name.focusAndWaitForCheck();
        assertEquals(RANGE, founded.message());
        form.saveBlocked();
        assertEquals(RANGE, founded.message());

        founded.fill("1849");
        closed.fill("1800");
        name.focusAndWaitForCheck();
        assertEquals("", founded.message());
        assertEquals("Must not be before foundedYear.", closed.message());
        form.saveBlocked();
        assertEquals("Must not be before foundedYear.", closed.message());
        form.discard();
    }

    @Test
    @Order(2)
    void aLensModelToLatestBeforeItsFromEarliestShowsItsMessage(Page page) {
        EntityList models = EntityList.open(page, "lensModels");
        models.filter("name", "7Artisans AF 10 mm");
        String[] code = new String[1];
        FlutterUi.waitForGraphQl(page, "CheckDataForm", () -> code[0] = models.edit(65, "lensModelForm").code());
        EntityForm form = EntityForm.current(page, code[0]);
        Field yearTo = form.field("toLatest");
        assertEquals("2026", form.field("fromEarliest").value());

        // The form is longer since W8: focusing a field below scrolls toLatest up, so its grid fits; since B2
        // (V0046, format and image circle before the note) it was `design`; since B8 (V0057, the counts and the
        // design left the model form) it is `imageCircleMm`, below the format
        FlutterUi.focusInput(page, form.field("imageCircleMm").locator());
        yearTo.openYearGrid();
        FlutterUi.waitForGraphQl(page, "CheckDataForm", () -> yearTo.pickYear(2020));
        assertEquals("Must not be before fromEarliest.", yearTo.message());
        form.saveBlocked();

        yearTo.fill(String.valueOf(Year.now().getValue() + 2));
        form.field("imageCircleMm").focusAndWaitForCheck(); // a field on screen below (elements until B8)
        assertEquals(RANGE, yearTo.message());
        form.discard();
    }
}

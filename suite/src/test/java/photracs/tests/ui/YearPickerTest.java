package photracs.tests.ui;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.Request;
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
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The year picker (FC3, element type YEAR_PICKER, dataForms.md; CW51A W6)
 * on the test form e2eYearPicker of snapshot/test-config.sql (lens models,
 * list E2E Year picker): ▲▼ step one year and are checked 300 ms after the
 * last click, the 📅 grid shows the decade around the value and a picked
 * year is checked at once, typing works and is checked on leaving. The
 * picker has no range of its own: the year rule of the test configuration
 * (1700..2100) gives the message. Facts from the snapshot: lens model 1
 * "1 Nikkor 10 mm f/2.8" has year 2011 and year to 2018. Nothing is saved:
 * every test leaves its form with Discard.
 */
@UiTest
@Order(108)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class YearPickerTest {

    private static final String FORM = "e2eYearPicker";
    private static final String YEAR_RANGE = "Year must be between 1700 and 2100.";

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    private static EntityForm openModel(Page page) {
        EntityList models = EntityList.open(page, "e2eYearPickerList");
        models.filter("name", "1 Nikkor 10 mm f/2.8");
        // Opening a stored record runs one check (validity.md VR7.1)
        String[] form = new String[1];
        FlutterUi.waitForGraphQl(page, "CheckDataForm", () -> form[0] = models.edit(1, FORM).code());
        return EntityForm.current(page, form[0]);
    }

    /** Whether the request is a check call. */
    private static boolean collects(Request r) {
        String body = r.postData();
        return r.url().endsWith("/graphql") && body != null && body.contains("CheckDataForm");
    }

    /** Longer than the 300 ms after which the picker reports its value for the check, with a margin. */
    private static final int NO_SECOND_CHECK_MS = 700;

    @Test
    @Order(1)
    void arrowsStepOneYearAndAreCheckedOnce300msAfterTheLastClick(Page page) {
        EntityForm form = openModel(page);
        Field year = form.field("e2eYPYear");
        assertEquals("2011", year.value());

        List<String> checks = new CopyOnWriteArrayList<>();
        List<Long> times = new CopyOnWriteArrayList<>();
        Consumer<Request> watch = r -> {
            if (collects(r)) {
                times.add(System.currentTimeMillis());
                checks.add(r.postData());
            }
        };
        page.onRequest(watch);
        try {
            long[] clicked = new long[1];
            // The check comes by itself, without leaving the field: awaited as a request
            page.waitForRequest(YearPickerTest::collects, () -> {
                year.stepYear(3);
                clicked[0] = System.currentTimeMillis();
            });
            // A check per click would come within the picker's 300 ms of the first: a pause longer
            // than that shows there is no second one (the picker's timing rule, kept as a pause; TK6)
            page.waitForTimeout(NO_SECOND_CHECK_MS);
            assertEquals(1, checks.size(), "one check for three clicks, not one per click: " + checks);
            assertTrue(checks.get(0).contains("\"e2eYPYear\":2014"), checks.get(0));
            long after = times.get(0) - clicked[0];
            assertTrue(after >= 250, "the check runs 300 ms after the last click, here after " + after + " ms");
            assertEquals("2014", year.value());

            year.stepYear(-1);
            assertEquals("2013", year.value());
        } finally {
            page.offRequest(watch);
        }

        // No range of its own: the rule gives the message, without leaving the field
        year.fill("2100");
        FlutterUi.waitForGraphQl(page, "CheckDataForm", () -> year.stepYear(1));
        assertEquals("2101", year.value());
        assertEquals(YEAR_RANGE, year.message());
        FlutterUi.waitForGraphQl(page, "CheckDataForm", () -> year.stepYear(-1));
        assertEquals("", year.message(), "back in range, the message goes");
        form.discard();
    }

    @Test
    @Order(2)
    void theGridShowsTheDecadeAroundTheValueAndAPickedYearIsCheckedAtOnce(Page page) {
        EntityForm form = openModel(page);
        Field year = form.field("e2eYPYear");
        assertEquals("2010 – 2019", year.openYearGrid());
        assertEquals("2000 – 2009", year.moveYearGrid(-1));
        assertEquals("2010 – 2019", year.moveYearGrid(1));
        assertEquals("1990 – 1999", year.moveYearGrid(-2));

        String body = FlutterUi.waitForGraphQl(page, "CheckDataForm", () -> year.pickYear(1995));
        assertFalse(year.isYearGridOpen(), "a picked year closes the grid");
        assertEquals("1995", year.value());
        assertEquals("", year.message(), body);

        // An empty picker opens on today's decade
        Field yearTo = form.field("e2eYPYearTo");
        yearTo.fill("");
        int now = Year.now().getValue();
        int decade = now - now % 10;
        assertEquals(decade + " – " + (decade + 9), yearTo.openYearGrid());
        FlutterUi.waitForGraphQl(page, "CheckDataForm", () -> yearTo.pickYear(decade));
        assertEquals(String.valueOf(decade), yearTo.value());
        form.discard();
    }

    @Test
    @Order(3)
    void typingWorksAndIsCheckedOnLeaving(Page page) {
        EntityForm form = openModel(page);
        Field year = form.field("e2eYPYear");
        Field name = form.field("e2eYPName");

        year.fill("1650");
        name.focusAndWaitForCheck();
        assertEquals(YEAR_RANGE, year.message());

        // The arrows go on from the typed year
        year.fill("1999");
        FlutterUi.waitForGraphQl(page, "CheckDataForm", () -> year.stepYear(1));
        assertEquals("2000", year.value());
        assertEquals("", year.message());
        form.discard();
    }
}

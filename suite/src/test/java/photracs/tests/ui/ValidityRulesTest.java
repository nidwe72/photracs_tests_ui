package photracs.tests.ui;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.Route;
import cyrodracs.testkit.EntityForm;
import cyrodracs.testkit.EntityList;
import cyrodracs.testkit.Field;
import cyrodracs.testkit.FlutterUi;
import cyrodracs.testkit.TestIds;
import cyrodracs.testkit.UiTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Validity rules in the form (FC1, validity.md VR7; CW51A W5b), on the test
 * forms of snapshot/test-config.sql: e2eValidity (lens models, list E2E
 * Validity) and e2eValidityParent (lens producers with a table of lens
 * models, list E2E Validity producers). Rules there: year 1700..2100 and
 * not before the producer's first year (own messages), kind OTHER fails
 * ("Kind OTHER is not allowed here."); on the lens test form
 * e2eLensValidity (list E2E Lens validity) focal to is shown for VARIOFOCAL
 * and RANGE only (lens model update A3b-2: focal moved to the lens).
 * Facts from the snapshot: lens model 1 "1 Nikkor 10 mm f/2.8" (WIDE,
 * 2011) passes every rule; lens model 471 "Albinar 2x Telekonverter" is
 * OTHER. Nothing is saved: every test leaves its form with Discard.
 */
@UiTest
@Order(107)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ValidityRulesTest {

    private static final String FORM = "e2eValidity";
    private static final String LENS_FORM = "e2eLensValidity";
    private static final String YEAR_RANGE = "Year must be between 1700 and 2100.";

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    private static EntityForm openModel(Page page, int id, String name) {
        EntityList models = EntityList.open(page, "e2eValidityList");
        models.filter("name", name);
        // Opening a stored record runs one check (VR7.1)
        String[] form = new String[1];
        FlutterUi.waitForGraphQl(page, "CheckDataForm", () -> form[0] = models.edit(id, FORM).code());
        return EntityForm.current(page, form[0]);
    }

    @Test
    @Order(1)
    void leavingAChangedFieldShowsItsMessageAndTheFocusStays(Page page) {
        EntityForm form = openModel(page, 1, "1 Nikkor 10 mm f/2.8");
        Field year = form.field("e2eVYear");
        Field name = form.field("e2eVName");
        assertEquals("", year.message(), "a valid stored record shows no message");

        year.fill("1600");
        name.focusAndWaitForCheck();
        assertEquals(YEAR_RANGE, year.message());

        // The message appeared while the name field had the focus: it keeps
        // the focus and the cursor
        String nameId = TestIds.field(FORM, "e2eVName");
        FlutterUi.FocusedInput focused = FlutterUi.waitForFocusedInput(page, nameId);
        assertNotNull(focused, "no text input has the focus");
        assertEquals(nameId, focused.testId(), "the focus stays in the name field");
        page.keyboard().press("End");
        page.keyboard().type("X");
        FlutterUi.nextFrames(page);
        FlutterUi.FocusedInput typed = FlutterUi.focusedInput(page);
        assertNotNull(typed);
        assertEquals("1 Nikkor 10 mm f/2.8X", typed.value(), "typing goes on in the name field");

        // Typing hides the field's own message; leaving shows the answer again
        year.fill("1601");
        FlutterUi.nextFrames(page);
        assertEquals("", year.message(), "typing hides the message");
        name.focusAndWaitForCheck();
        assertEquals(YEAR_RANGE, year.message());

        year.fill("2001");
        name.focusAndWaitForCheck();
        assertEquals("", year.message(), "a fixed value clears the message");
        form.discard();
    }

    @Test
    @Order(2)
    void aPickedValueIsCheckedAtOnceAndAMessageBlocksSave(Page page) {
        EntityForm form = openModel(page, 1, "1 Nikkor 10 mm f/2.8");
        FlutterUi.waitForGraphQl(page, "CheckDataForm", () -> form.field("e2eVKind").choose("OTHER"));
        assertEquals("Kind OTHER is not allowed here.", form.field("e2eVKind").message());

        form.saveBlocked();
        assertEquals("Kind OTHER is not allowed here.", form.field("e2eVKind").message());
        form.discard();
    }

    @Test
    @Order(3)
    void aStoredRecordShowsItsMessagesOnOpening(Page page) {
        EntityForm form = openModel(page, 471, "Albinar 2x Telekonverter");
        assertEquals("Kind OTHER is not allowed here.", form.field("e2eVKind").message());
        form.back(0);
    }

    @Test
    @Order(4)
    void aDecimalInAYearFieldIsAMessageAndTheFormKeepsWorking(Page page) {
        // On the lens test form since lens model update A3b-2 (focal moved to the lens): lens 1 is UNIFOCAL
        EntityList lenses = EntityList.open(page, "e2eLensValidityList");
        lenses.filter("version.model.name", "1 Nikkor 10 mm f/2.8");
        String[] code = new String[1];
        FlutterUi.waitForGraphQl(page, "CheckDataForm", () -> code[0] = lenses.edit(1, LENS_FORM).code());
        EntityForm form = EntityForm.current(page, code[0]);
        form.field("e2eVFromYear").fill("19.5");
        form.field("e2eVFocalFrom").focusAndWaitForCheck();
        assertEquals("whole number expected", form.field("e2eVFromYear").message());

        // The evaluation still works: 'focal to' appears for a zoom
        FlutterUi.waitForGraphQl(page, "Evaluate", () -> form.field("e2eVFocalKind").choose("VARIOFOCAL"));
        page.getByTestId(TestIds.field(LENS_FORM, "e2eVFocalTo")).waitFor();
        assertEquals("whole number expected", form.field("e2eVFromYear").message());
        form.discard();
        EntityList.current(page, "e2eLensValidityList").filter("version.model.name", "");
    }

    @Test
    @Order(5)
    void theServerRefusesWhenTheCheckCallFailed(Page page) {
        EntityForm form = openModel(page, 1, "1 Nikkor 10 mm f/2.8");
        // The check call fails (network): nothing is blocked, the server refuses
        Consumer<Route> abortChecks = route -> {
            String body = route.request().postData();
            if (body != null && body.contains("CheckDataForm")) route.abort();
            else route.resume();
        };
        page.route("**/graphql", abortChecks);
        try {
            form.field("e2eVYear").fill("1600");
            String body = form.save();
            assertTrue(body.contains(YEAR_RANGE), body);
            FlutterUi.nextFrames(page);
            page.waitForCondition(() -> form.result().contains("Field 'e2eVYear': " + YEAR_RANGE));
            assertEquals("", form.field("e2eVYear").message(), "no check answer, no message");
        } finally {
            page.unroute("**/graphql", abortChecks);
        }
        form.discard();
    }

    @Test
    @Order(6)
    void aRowOfANewProducerIsCheckedOnSubmitAndNamedOnTheProducersSave(Page page) {
        EntityList producers = EntityList.open(page, "e2eValidityParentList");
        EntityForm form = producers.add("e2eValidityParent");
        form.field("e2eVPFromYear").fill("1950");

        EntityForm row = form.grid("e2eVPModels").add(FORM);
        row.field("e2eVName").fill("w5b row");
        row.field("e2eVYear").fill("1600");
        // The row editor's Submit runs the check (without the producer)
        row.saveBlocked();
        assertEquals(YEAR_RANGE, row.field("e2eVYear").message());
        // 1920 passes without the producer, which starts in 1950
        row.field("e2eVYear").fill("1920");
        form = row.keepAsPending("e2eValidityParent");
        assertEquals(1, form.grid("e2eVPModels").pendingIds("name").size(), "one pending row");

        form.saveBlocked();
        assertEquals("Row 1: field 'e2eVYear': Year must not be before the producer's first year 1950.",
                form.field("e2eVPModels").message());
        form.discard();
    }
}

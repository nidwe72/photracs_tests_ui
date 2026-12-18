package photracs.tests.ui;

import com.microsoft.playwright.Page;
import cyrodracs.testkit.EntityList;
import cyrodracs.testkit.FlutterUi;
import cyrodracs.testkit.UiTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Yes/no cells (gridElement.md G1.6.11): a boolean column shows ✓ for
 * true and an empty cell for false, not the words "true"/"false". Since
 * lens model update A2c the app's lists have no yes/no column (the lens
 * model list lost Doubtful), so the test list E2E Year picker of
 * test-config.sql shows the model's milestone. Facts from the snapshot:
 * of the lens models named "Minolta AF 50 mm f/1.", 261 (f/1.7) is a
 * milestone, 260 (f/1.4) is not. The form tables of a company show the
 * yes/no column Directed since B6b (V0055; CompaniesAndBrandsTest).
 */
@UiTest
@Order(9)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class BooleanCellsTest {

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    @Test
    void aYesNoColumnShowsACheckMarkForTrueAndNothingForFalse(Page page) {
        EntityList models = EntityList.open(page, "e2eYearPickerList");
        models.filter("name", "Minolta AF 50 mm f/1.");
        assertEquals(List.of("260", "261"), models.rowIds("milestone").stream().sorted().toList());
        assertEquals("✓", models.cellText(261, "milestone"), "milestone = true");
        assertEquals("", models.cellText(260, "milestone"), "milestone = false");
        models.filter("name", "");
    }
}

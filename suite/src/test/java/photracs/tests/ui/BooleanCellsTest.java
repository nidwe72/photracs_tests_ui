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
 * true and an empty cell for false, not the words "true"/"false". Facts
 * from the snapshot: of the lens models named "Mamiya-Sekor C 80 mm",
 * 42 (f/1,9) is doubtful, 43 (f/2,8) is not. No form table of the photo
 * app has a yes/no column; the frontend widget test covers that case.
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
        EntityList models = EntityList.open(page, "lensModels");
        models.filter("name", "Mamiya-Sekor C 80 mm");
        assertEquals(List.of("42", "43"), models.rowIds("doubtful").stream().sorted().toList());
        assertEquals("✓", models.cellText(42, "doubtful"), "doubtful = true");
        assertEquals("", models.cellText(43, "doubtful"), "doubtful = false");
        models.filter("name", "");
    }
}

package photracs.tests.ui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;
import cyrodracs.testkit.EntityList;
import cyrodracs.testkit.FlutterUi;
import cyrodracs.testkit.FormGrid;
import cyrodracs.testkit.TestIds;
import cyrodracs.testkit.UiTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A row other rows still reference is not deleted; the app says which rows
 * (framework phase B). Both delete paths: a form's GRID and an entity list.
 */
@UiTest
@Order(90)
class DeleteRefusedTest {

    private EntityList producers;

    @BeforeEach
    void openList(Page page) {
        FlutterUi.open(page);
        producers = EntityList.open(page, "cameraProducers");
    }

    @Test
    void deletingAReferencedMappingInTheGridShowsTheErrorAndTheRowStays(Page page) {
        // Chinon (9): mapping 7 (M42) is used by Chinon's 2 cameras
        FormGrid grid = producers.edit(9, "cameraProducer").grid("lensMountMappings");
        grid.deleteRow(7);
        Locator error = page.getByTestId(TestIds.GRID_DELETE_ERROR);
        error.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.ATTACHED));
        String text = FlutterUi.text(error);
        assertTrue(text.contains("Cannot delete CameraLensMount2CameraProducer 7: still referenced by 2 Camera"), text);
        assertTrue(grid.rowIds("cameraLensMount").contains("7"), "the row stays");
    }

    @Test
    void deletingAReferencedProducerInTheListShowsTheReferrersAndTheListStays() {
        int before = producers.total();
        String text = producers.deleteRefused(7);
        assertEquals("Cannot delete CameraProducer 7: still referenced by "
                + "1 CameraLensMount (2) and 2 CameraLensMount2CameraProducer (2, 5).", text);
        assertEquals(before, producers.total());
        assertTrue(producers.rowIds("company.name").contains("7"), "Pentax is still listed");
    }
}

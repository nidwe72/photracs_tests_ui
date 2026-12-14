package photracs.tests.ui;

import com.microsoft.playwright.Page;
import cyrodracs.testkit.EntityForm;
import cyrodracs.testkit.EntityList;
import cyrodracs.testkit.FlutterUi;
import cyrodracs.testkit.FormGrid;
import cyrodracs.testkit.UiTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Child rows in a form's GRID (framework phase T: today's behaviour,
 * pinned before the parent–child step changes it). Producer form,
 * GRID {@code lensMountMappings}, child form {@code lensMountMappingForm}.
 */
@UiTest
@Order(110)
class ParentChildTest {

    private static final String GRID = "lensMountMappings";
    private static final String MOUNT = "cameraLensMount";

    private EntityList producers;

    @BeforeEach
    void openList(Page page) {
        FlutterUi.open(page);
        producers = EntityList.open(page, "cameraProducers");
    }

    @Test
    void plusOnASavedProducerAddsAStoredRow(Page page) {
        // Minolta (4) has no mappings in the snapshot; not Pentax, whose
        // rows other tests read
        EntityForm form = producers.edit(4, "cameraProducer");
        FormGrid grid = form.grid(GRID);
        Set<String> before = new HashSet<>(grid.rowIds(MOUNT));

        EntityForm child = grid.add("lensMountMappingForm");
        // filteredEntitySelect.md F8: the producer comes from the parent,
        // shown as locked text, no option list
        assertTrue(child.field("cameraProducer").isLocked());
        assertEquals("Minolta", child.field("cameraProducer").value());
        child.field("cameraLensMount").choose("F-Mount (Nikon)");
        child.save();

        form = EntityForm.current(page, "cameraProducer");
        FormGrid after = form.grid(GRID);
        page.waitForCondition(() -> after.rowIds(MOUNT).size() == before.size() + 1);
        List<String> added = after.rowIds(MOUNT).stream().filter(id -> !before.contains(id)).toList();
        assertEquals(1, added.size(), "new rows: " + added);
        assertEquals("F-Mount", after.cellText(added.get(0), MOUNT));
        assertTrue(after.pendingIds(MOUNT).isEmpty(), "a saved parent's child is stored, not pending");
    }

    @Test
    void aNewProducerShowsNoRowsAndStoresTwoPendingRowsOnSave(Page page) {
        String name = "e2e-pc-" + System.currentTimeMillis();
        EntityForm form = producers.add("cameraProducer");
        form.field("name").fill(name);
        assertEquals(0, form.grid(GRID).rowCount(MOUNT), "a new producer shows no rows");

        form = form.grid(GRID).add("lensMountMappingForm").pick("cameraLensMount", "M42 (ZeissIkon)")
                .keepAsPending("cameraProducer");
        form = form.grid(GRID).add("lensMountMappingForm").pick("cameraLensMount", "X-Mount (Fuji)")
                .keepAsPending("cameraProducer");
        FormGrid pending = form.grid(GRID);
        assertEquals(2, pending.pendingIds(MOUNT).size(), "two pending rows");
        assertTrue(pending.rowIds(MOUNT).isEmpty(), "nothing stored yet");

        form.save();
        producers = EntityList.current(page, "cameraProducers");
        producers.filter("name", name);
        List<String> rows = producers.rowIds("name");
        assertEquals(1, rows.size(), "producers named " + name + ": " + rows);

        FormGrid stored = producers.edit(rows.get(0), "cameraProducer").grid(GRID);
        page.waitForCondition(() -> stored.rowIds(MOUNT).size() == 2);
        List<String> mounts = stored.rowIds(MOUNT).stream().map(id -> stored.cellText(id, MOUNT)).sorted().toList();
        assertEquals(List.of("M42", "X-Mount"), mounts);
    }
}

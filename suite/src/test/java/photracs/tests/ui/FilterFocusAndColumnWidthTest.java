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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CW51A W1 (gridElement.md G1.6.10): a column filter keeps the focus and
 * the cursor while a word is typed slowly (each key after the debounce, so
 * the grid is rebuilt between keys), and column widths the user dragged
 * stay when the filter changes, the grid reloads or the list/form is
 * opened again, until the browser reloads. In a list and in a form table.
 */
@UiTest
@Order(8)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class FilterFocusAndColumnWidthTest {

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    private static void assertWidth(double expected, double actual, String when) {
        assertEquals(expected, actual, 2.0, "column width " + when);
    }

    private static void press(Page page, String key, int times) {
        for (int i = 0; i < times; i++) page.keyboard().press(key);
    }

    @Test
    @Order(1)
    void listFilterKeepsFocusAndDraggedWidthsStay(Page page) {
        EntityList cameras = EntityList.open(page, "cameras");
        double name0 = cameras.columnWidth("name");
        double producer0 = cameras.columnWidth("producer");
        cameras.dragColumnBorder("name", 80);
        double name = cameras.columnWidth("name");
        double producer = cameras.columnWidth("producer");
        assertTrue(name > name0 + 40, "name column wider after the drag: " + name0 + " -> " + name);
        assertTrue(producer < producer0 - 40, "the neighbour gives the width: " + producer0 + " -> " + producer);

        cameras.focusFilter("name");
        cameras.typeSlowly("name", "Nkon");
        press(page, "ArrowLeft", 3);         // cursor after "N"
        cameras.typeSlowly("name", "i");     // "Nikon", cursor stays after "Ni"
        press(page, "End", 1);
        cameras.typeSlowly("name", " F2S");
        assertEquals(List.of("214", "215"), cameras.rowIds("name"), "cameras whose name contains 'Nikon F2S'");
        assertWidth(name, cameras.columnWidth("name"), "of name after filtering");
        assertWidth(producer, cameras.columnWidth("producer"), "of producer after filtering");

        cameras.reload();
        assertEquals(List.of("214", "215"), cameras.rowIds("name"), "the filter stays after Reload");
        assertWidth(name, cameras.columnWidth("name"), "of name after Reload");
        assertWidth(producer, cameras.columnWidth("producer"), "of producer after Reload");

        EntityList.open(page, "companies");
        cameras = EntityList.open(page, "cameras");
        assertWidth(name, cameras.columnWidth("name"), "of name after opening the list again");
        assertWidth(producer, cameras.columnWidth("producer"), "of producer after opening the list again");
    }

    @Test
    @Order(2)
    void formTableFilterKeepsFocusAndDraggedWidthsStay(Page page) {
        EntityList companies = EntityList.open(page, "companies");
        companies.filter("name", "Leitz");
        FormGrid names = companies.edit(156, "companyForm").grid("names");
        double name0 = names.columnWidth("name");
        double from0 = names.columnWidth("fromYear");
        names.dragColumnBorder("name", 60);
        double name = names.columnWidth("name");
        double from = names.columnWidth("fromYear");
        assertTrue(name > name0 + 30, "name column wider after the drag: " + name0 + " -> " + name);
        assertTrue(from < from0 - 30, "the neighbour gives the width: " + from0 + " -> " + from);

        names.focusFilter("name");
        names.typeSlowly("name", "Lica");
        press(page, "ArrowLeft", 3);         // cursor after "L"
        names.typeSlowly("name", "e");       // "Leica"
        assertEquals(List.of("285", "286"), names.rowIds("name").stream().sorted().toList(),
                "names that contain 'Leica'");
        assertWidth(name, names.columnWidth("name"), "of name after filtering");
        assertWidth(from, names.columnWidth("fromYear"), "of fromYear after filtering");

        names.reload();
        assertEquals(List.of("285", "286"), names.rowIds("name").stream().sorted().toList(),
                "the filter stays after Reload");
        assertWidth(name, names.columnWidth("name"), "of name after Reload");
        assertWidth(from, names.columnWidth("fromYear"), "of fromYear after Reload");

        EntityForm.current(page, "companyForm").back(0);
        FormGrid again = EntityList.current(page, "companies").edit(156, "companyForm").grid("names");
        assertWidth(name, again.columnWidth("name"), "of name after opening the form again");
        assertWidth(from, again.columnWidth("fromYear"), "of fromYear after opening the form again");
        EntityForm.current(page, "companyForm").back(0);
    }
}

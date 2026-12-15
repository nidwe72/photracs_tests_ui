package photracs.tests.ui;

import com.microsoft.playwright.Page;
import cyrodracs.testkit.EntityForm;
import cyrodracs.testkit.EntityList;
import cyrodracs.testkit.Field;
import cyrodracs.testkit.FlutterUi;
import cyrodracs.testkit.FormGrid;
import cyrodracs.testkit.UiTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Camera Role form and the role years after migration V0020 (topic
 * CW51A, phase W9, AU5; lenses.md L17.9): "+" in the camera roles table of
 * the company form opens the form {@code cameraRoleForm} (company locked,
 * the role's years as year pickers with rules), and the camera producer
 * form shows the role years before its mount table. Facts from the
 * snapshot: company 156 Leitz has one camera role, producer 13, cameras
 * from 1886, no end. The role added here is deleted again.
 */
@UiTest
@Order(111)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CameraRoleFormTest {

    private static final String ROLES = "cameraRoles";
    private static final String FROM = "fromYear";

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    private EntityForm leitz(Page page) {
        EntityList companies = EntityList.open(page, "companies");
        companies.filter("name", "Leitz");
        return companies.edit(156, "companyForm");
    }

    @Test
    @Order(1)
    void plusInTheCameraRolesOpensTheCameraRoleFormAndTheRowShowsItsYears(Page page) {
        EntityForm company = leitz(page);
        FormGrid roles = company.grid(ROLES);
        assertEquals("1886", roles.cellText(13, FROM), "the stored role shows its years");
        Set<String> before = new HashSet<>(roles.rowIds(FROM));

        assertEquals("cameraRoleForm", roles.clickAdd(), "'+' of the camera roles opens the Camera Role form");
        EntityForm role = EntityForm.current(page, "cameraRoleForm");
        assertTrue(role.field("company").isLocked(), "the company comes from the table");
        assertEquals("Leitz", role.field("company").value());

        // the years are year pickers with the rules of W7
        Field from = role.field(FROM);
        Field to = role.field("toYear");
        from.fill("1930");
        to.focusAndWaitForCheck();
        to.fill("1925");
        from.focusAndWaitForCheck();
        assertEquals("Must not be before fromYear.", to.message());
        role.saveBlocked();

        to.fill("1935");
        from.focusAndWaitForCheck();
        assertEquals("", to.message());
        String body = role.save();
        assertFalse(body.contains("\"errors\""), body);

        FormGrid after = EntityForm.current(page, "companyForm").grid(ROLES);
        page.waitForCondition(() -> after.rowIds(FROM).size() == before.size() + 1);
        List<String> added = after.rowIds(FROM).stream().filter(id -> !before.contains(id)).toList();
        assertEquals(1, added.size(), "new rows: " + added);
        assertEquals("1930", after.cellText(added.get(0), FROM));
        assertEquals("1935", after.cellText(added.get(0), "toYear"));

        String deleted = after.deleteRow(added.get(0));
        assertFalse(deleted.contains("\"errors\""), deleted);
        page.waitForCondition(() -> after.rowIds(FROM).size() == before.size());
        EntityForm.current(page, "companyForm").back(0);
    }

    @Test
    @Order(2)
    void theCameraProducerFormShowsTheRoleYearsBeforeItsMountTable(Page page) {
        EntityList producers = EntityList.open(page, "cameraProducers");
        producers.filter("company.name", "Leitz");
        EntityForm form = producers.edit(13, "cameraProducer");
        assertEquals("Leitz", form.field("company").value());
        assertEquals("1886", form.field("roleFromYear").value());
        assertEquals("", form.field("roleToYear").value());
        assertFalse(form.field("roleFromYear").isLocked(), "the role's own years are editable");
        double years = form.field("roleToYear").locator().boundingBox().y;
        double table = form.grid("lensMountMappings").grid().boundingBox().y;
        assertTrue(years < table, "role years (y " + years + ") above the mount table (y " + table + ")");
        form.back(0);
        EntityList.current(page, "cameraProducers").filter("company.name", "");
    }
}

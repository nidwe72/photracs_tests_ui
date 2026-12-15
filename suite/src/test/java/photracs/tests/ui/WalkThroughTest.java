package photracs.tests.ui;

import com.microsoft.playwright.Page;
import cyrodracs.testkit.FieldValues;
import cyrodracs.testkit.FlutterUi;
import cyrodracs.testkit.KnownGaps;
import cyrodracs.testkit.ScreenConfig;
import cyrodracs.testkit.ScreenConfig.Grid;
import cyrodracs.testkit.ScreenConfig.View;
import cyrodracs.testkit.UiTest;
import cyrodracs.testkit.WalkThrough;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Map;

/**
 * The walk-through of the photracs app (testing.md T10): every list, its
 * first record, "+" with a new record that is saved, reopened and deleted,
 * and every table inside a form that a list opens. What is walked comes
 * from the configuration (testkit {@link WalkThrough}); this class only
 * adds the app's value hints and its known gaps.
 *
 * <p>The test configuration's views (ids >= 100000, snapshot/test-config.sql)
 * are walked too: they are part of the menu of the test database and add
 * field types the app's own forms do not have (TEXTAREA, SELECT,
 * year-month, a dotted binding). Tables of forms that no list opens
 * (the test forms e2eParentForm, e2eMountForm, e2eMappingForm) are not
 * walked; the class ParentChildTest and the backend tests cover them.
 */
@UiTest
@Order(120)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class WalkThroughTest {

    /** Values for fields of the photo app (key form.element); hinted fields are filled even when optional. */
    static final Map<String, String> HINTS = Map.of(
            "companyForm.foundedYear", "2000",
            "lensModelForm.year", "2000",
            "lensModelForm.focal", "50",
            "lensForm.fromYear", "2000");

    /** Checks known to fail, with the CW51A phase that fixes them (KnownGaps keys). */
    static final Map<String, String> KNOWN_GAPS = Map.of(
            "locked:lensModelForm.kind", "until W3: enum shown as locked text, no SELECT of the enum values",
            "locked:lensForm.mountCertainty", "until W3: enum shown as locked text, no SELECT of the enum values",
            "columns:companyForm.cameraRoles", "until W9: '+' of the camera roles opens the old camera producer form, which has no role years",
            "columns:cameraProducer.lensMountMappings", "until W9 (proposed, W0 finding): the table shows a comment column, the assignment form has no comment field");

    private static final ScreenConfig CONFIG = ScreenConfig.load();
    private WalkThrough walk;

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
        walk = new WalkThrough(page, CONFIG, new FieldValues(HINTS), new KnownGaps(KNOWN_GAPS));
    }

    static List<View> lists() {
        return CONFIG.entityLists().stream().toList();
    }

    static List<View> addableLists() {
        return CONFIG.entityLists().stream().filter(v -> v.allowAdd() && v.dataFormRef() != null).toList();
    }

    static List<Grid> grids() {
        return CONFIG.grids().stream()
                .filter(g -> g.element().allowAdd() && g.element().dataFormRef() != null)
                .filter(g -> CONFIG.listOpening(g.form().code()).isPresent())
                .toList();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("lists")
    @Order(1)
    void listAndFirstRecord(View view) {
        walk.openListAndFirstRecord(view);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("addableLists")
    @Order(2)
    void createReopenDelete(View view) {
        walk.createReopenDelete(view);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("grids")
    @Order(3)
    void gridRowAddAndDelete(Grid grid) {
        walk.addAndDeleteGridRow(grid);
    }
}

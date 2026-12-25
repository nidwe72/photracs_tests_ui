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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.extension.TestWatcher;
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
 * year-month, a dotted binding, validity rules). Tables of forms that no list opens
 * (the test forms e2eParentForm, e2eMountForm, e2eMappingForm) are not
 * walked; the class ParentChildTest and the backend tests cover them.
 */
@UiTest
@Order(120)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class WalkThroughTest {

    /**
     * Values for fields of the photo app (key form.element); hinted fields are filled even when optional.
     * The year values pass the app's year rules (V0017, CW51A W7): 1700 .. next year, "to" not before
     * "from"; every year field gets one, so the walk-through also saves a "to" year.
     */
    static final Map<String, String> HINTS = Map.ofEntries(
            Map.entry("companyForm.foundedYear", "2000"),
            Map.entry("companyForm.closedYear", "2001"),
            Map.entry("companyNameForm.fromYear", "2000"),
            Map.entry("companyNameForm.toYear", "2001"),
            Map.entry("lensProducerForm.fromYear", "2000"),
            Map.entry("lensProducerForm.toYear", "2001"),
            // the dating block (V0028, lens model update A2c); datingCertainty is mandatory (first option)
            Map.entry("lensModelForm.fromEarliest", "2000"),
            Map.entry("lensModelForm.fromLatest", "2001"),
            Map.entry("lensModelForm.toEarliest", "2002"),
            Map.entry("lensModelForm.toLatest", "2003"),
            Map.entry("lensModelForm.datingReason", "walk-through dating reason"),
            // lens model numbers pass the W8 rules (V0019)
            Map.entry("lensModelForm.elements", "6"),
            Map.entry("lensModelForm.groups", "4"),
            // the role years (V0020, CW51A W9)
            Map.entry("cameraRoleForm.fromYear", "2000"),
            Map.entry("cameraRoleForm.toYear", "2001"),
            Map.entry("cameraProducer.roleFromYear", "2000"),
            Map.entry("cameraProducer.roleToYear", "2001"),
            // the lens dating block (V0043, lens model update B1; fromYear / toYear before); datingCertainty
            // is mandatory (first option)
            Map.entry("lensForm.fromEarliest", "2000"),
            Map.entry("lensForm.fromLatest", "2001"),
            Map.entry("lensForm.toEarliest", "2002"),
            Map.entry("lensForm.toLatest", "2003"),
            Map.entry("lensForm.datingReason", "walk-through dating reason"),
            // focal and aperture on the lens since A3b-2 (V0033; on the model form before): the walker
            // picks the first focal kind, UNIFOCAL, so the "to" fields are hidden and get no hint
            Map.entry("lensForm.focalFrom", "50"),
            Map.entry("lensForm.apertureFrom", "1.4"),
            // the mount years (V0025, lens model update A1b)
            Map.entry("cameraLensMount.fromYear", "2000"),
            Map.entry("cameraLensMount.toYear", "2001"),
            // the shutter screens (V0037, lens model update A4b)
            Map.entry("lensShutterForm.fromYear", "2000"),
            Map.entry("lensShutterForm.toYear", "2001"),
            Map.entry("shutterProducerForm.fromYear", "2000"),
            Map.entry("shutterProducerForm.toYear", "2001"),
            // B7 (V0048): a model relation needs a model or at least a company (modelRelationTargetValid)
            Map.entry("lensModelRelationForm.toCompany", "Leitz"),
            Map.entry("lensModelNameForm.fromYear", "2000"),
            Map.entry("lensModelNameForm.toYear", "2001"),
            // B6 (V0050): a company relation needs another company than its own (companyRelationOtherValid; the
            // locked parent side keeps its value), a builder a company or a text (modelBuilderCompanyOrTextValid)
            Map.entry("companyRelationForm.company", "Leitz"),
            Map.entry("companyRelationForm.otherCompany", "Leitz"),
            Map.entry("companyRelationForm.fromYear", "2000"),
            Map.entry("companyRelationForm.toYear", "2001"),
            Map.entry("brandOwnershipForm.fromYear", "2000"),
            Map.entry("brandOwnershipForm.toYear", "2001"),
            Map.entry("lensModelBuilderForm.text", "walk-through builder"),
            Map.entry("lensModelBuilderForm.fromYear", "2000"),
            Map.entry("lensModelBuilderForm.toYear", "2001"),
            // B9 (V0060): the setup rows are unique per construction / surface / position: a number the
            // imported rows do not use
            Map.entry("constructionSurfaceForm.surfaceIndex", "99"),
            Map.entry("asphericCoefficientForm.power", "98"),
            Map.entry("zoomPositionForm.position", "99"),
            Map.entry("zoomGapForm.surfaceIndex", "99"),
            // B10 (V0062): the line years pass lensLineFromYearValid / lensLineToYearValid
            Map.entry("lensLineForm.fromYear", "2000"),
            Map.entry("lensLineForm.toYear", "2001"),
            // test configuration: a new lens producer needs its company
            Map.entry("e2eValidityParent.e2eVPCompany", "Agilux Ltd."));

    /**
     * Checks known to fail, with the CW51A phase that fixes them (KnownGaps keys). None left since W9
     * (V0020: the Camera Role form, the comment field of the mount assignment form).
     */
    static final Map<String, String> KNOWN_GAPS = Map.of();

    private static final ScreenConfig CONFIG = ScreenConfig.load();
    private WalkThrough walk;

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
        walk = new WalkThrough(page, CONFIG, new FieldValues(HINTS), new KnownGaps(KNOWN_GAPS));
    }

    /**
     * A failed step can leave a form or the "Unsaved changes" dialog open, and every later test of the
     * class would then fail too (BCP4: one failure, 16 timeouts after it); after a failure the next test
     * starts on a freshly loaded app, as in the demo's walk-through (TK6).
     */
    private boolean reload;

    @RegisterExtension
    final TestWatcher afterFailure = new TestWatcher() {
        @Override
        public void testFailed(ExtensionContext context, Throwable cause) {
            reload = true;
        }
    };

    @BeforeEach
    void reloadAfterFailure(Page page) {
        if (!reload) return;
        reload = false;
        FlutterUi.open(page);
    }

    static List<View> lists() {
        return CONFIG.entityLists().stream().toList();
    }

    static List<View> addableLists() {
        return CONFIG.entityLists().stream().filter(v -> v.allowAdd() && v.dataFormRef() != null).toList();
    }

    static List<Grid> grids() {
        return CONFIG.grids().stream()
                .filter(g -> !g.element().readOnly())
                .filter(g -> g.element().allowAdd() && g.element().dataFormRef() != null)
                .filter(g -> CONFIG.listOpening(g.form().code()).isPresent())
                // a table a visibility rule may hide is not walked: the lens form's option table shows only for
                // a lens on a Shutter mount (V0037), and the first lens of the list is not one; ShutterScreensTest
                .filter(g -> !g.element().hasVisibilityRule())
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

    /** Read-only tables (gridElement.md G9.8.4: Editable false) of forms a list opens, without a visibility rule. */
    static List<Grid> readOnlyGrids() {
        return CONFIG.grids().stream()
                .filter(g -> g.element().readOnly())
                .filter(g -> CONFIG.listOpening(g.form().code()).isPresent())
                .filter(g -> !g.element().hasVisibilityRule())
                .toList();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("readOnlyGrids")
    @Order(4)
    void readOnlyGridHasNoActions(Grid grid) {
        walk.readOnlyGridHasNoActions(grid);
    }
}

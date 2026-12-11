package cyrodracs.testkit;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

/** An open DataForm editor. */
public final class EntityForm {
    private final Page page;
    private final String form;

    private EntityForm(Page page, String form) {
        this.page = page;
        this.form = form;
    }

    /** The form that is currently open (waits until it is in the page). */
    public static EntityForm current(Page page, String form) {
        page.getByTestId(TestIds.form(form))
                .waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.ATTACHED));
        return new EntityForm(page, form);
    }

    public Field field(String element) {
        return new Field(page, page.getByTestId(TestIds.field(form, element)));
    }

    /** A GRID element of this form. */
    public FormGrid grid(String element) {
        return new FormGrid(page, form + "." + element);
    }

    /** Clicks the save button and waits for the save to reach the backend. */
    public void save() {
        Locator save = page.getByTestId(TestIds.formSave(form));
        FlutterUi.waitForGraphQl(page, "SaveFormData", () -> FlutterUi.click(save));
    }

    /** Goes back along the editor path (0 = the list). */
    public void back(int depth) {
        FlutterUi.click(page.getByTestId(TestIds.path(depth)));
    }
}

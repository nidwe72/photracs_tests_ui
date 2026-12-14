package cyrodracs.testkit;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.util.List;

/** A GRID element inside a form; scope is {@code <form>.<element>}. */
public final class FormGrid {
    private final Page page;
    private final String scope;

    FormGrid(Page page, String scope) {
        this.page = page;
        this.scope = scope;
    }

    public Locator grid() { return page.getByTestId(TestIds.grid(scope)); }

    public Locator cell(Object pk, String column) {
        return page.getByTestId(TestIds.cell(scope, pk, column));
    }

    public String cellText(Object pk, String column) {
        Locator c = cell(pk, column);
        c.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.ATTACHED));
        return FlutterUi.text(c);
    }

    /**
     * Clicks "+" of this GRID and returns the child form it opens. A saved
     * parent: the child's save is a normal save ({@link EntityForm#save}).
     * An unsaved parent: the child becomes a pending row
     * ({@link EntityForm#keepAsPending}).
     */
    public EntityForm add(String childForm) {
        FlutterUi.click(page.getByTestId(TestIds.gridButton(scope, "add")));
        return EntityForm.current(page, childForm);
    }

    /** Deletes a saved row (delete icon + confirm) and waits for the backend's answer. */
    public void deleteRow(Object pk) {
        FlutterUi.click(page.getByTestId(TestIds.rowAction(scope, pk, "delete")));
        Locator confirm = page.getByTestId(TestIds.DIALOG_CONFIRM);
        FlutterUi.waitForGraphQl(page, "DeleteGridEntity", () -> FlutterUi.click(confirm));
    }

    /** Indexes of the pending (unsaved) rows, from the cells of {@code column}. */
    public List<String> pendingIds(String column) {
        return FlutterUi.idsMatching(page, "grid." + scope + ".pending.", "." + column);
    }

    /** Rows shown: saved plus pending, counted by the cells of {@code column}. */
    public int rowCount(String column) {
        grid().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.ATTACHED));
        return rowIds(column).size() + pendingIds(column).size();
    }

    /** Primary keys of the rendered (saved) rows, from the cells of {@code column}. */
    public List<String> rowIds(String column) {
        return FlutterUi.idsMatching(page, "grid." + scope + ".row.", "." + column);
    }
}

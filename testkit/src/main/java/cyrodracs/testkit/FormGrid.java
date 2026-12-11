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

    /** Primary keys of the rendered (saved) rows, from the cells of {@code column}. */
    public List<String> rowIds(String column) {
        return FlutterUi.idsMatching(page, "grid." + scope + ".row.", "." + column);
    }
}

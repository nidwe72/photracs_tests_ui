package cyrodracs.testkit;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

/** A form field, found by its test ID {@code field.<form>.<element>}. */
public final class Field {
    private final Page page;
    private final Locator root;

    Field(Page page, Locator root) {
        this.page = page;
        this.root = root;
    }

    public Locator locator() { return root; }

    private Locator input() { return root.locator("input, textarea").first(); }

    private boolean hasInput() {
        root.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.ATTACHED));
        return root.locator("input, textarea").count() > 0;
    }

    /**
     * The value shown. Text fields: the input's value, which Flutter fills
     * only while the field has focus (testing.md T4.3), so the field is
     * focused first. Selects show "label + value" as two lines; the value
     * line is returned. Read-only fields (dotted bindings) show the value as
     * text under the test ID {@code field.<form>.<element>.value}.
     */
    public String value() {
        // Read-only fields show their value as text with its own test ID
        // (recognised by the lock; after a rebuild the value node may still
        // be on its way, so it is awaited)
        root.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.ATTACHED));
        if (root.locator("[flt-semantics-identifier$='.locked']").count() > 0) {
            Locator readOnly = root.locator("[flt-semantics-identifier$='.value']").first();
            readOnly.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.ATTACHED));
            return FlutterUi.text(readOnly);
        }
        if (hasInput()) {
            input().focus();
            page.waitForTimeout(100); // Flutter syncs the value on focus
            return input().inputValue();
        }
        String t = root.textContent();
        if (t == null) return "";
        java.util.List<String> lines = t.strip().lines().map(String::strip)
                .filter(l -> !l.isEmpty()).toList();
        return lines.isEmpty() ? "" : lines.get(lines.size() - 1);
    }

    /** Whether the field is shown locked (not editable); {@link #value} reads its text then. */
    public boolean isLocked() {
        root.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.ATTACHED));
        return root.locator("[flt-semantics-identifier$='.locked']").count() > 0;
    }

    /** Replaces the text of a text field. */
    public void fill(String text) {
        if (!hasInput()) throw new AssertionError("field has no text input: " + root);
        FlutterUi.focusInput(page, root);
        FlutterUi.replaceText(page, text);
    }

    /**
     * Opens a select field and picks the option with this exact text. A
     * select that still loads its options shows only its label and ignores
     * clicks, so the click waits until it shows a value line too ("(none)"
     * or the current choice).
     */
    public void choose(String optionText) {
        root.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.ATTACHED));
        page.waitForCondition(() -> {
            String t = root.textContent();
            return t != null && t.strip().lines().map(String::strip).filter(l -> !l.isEmpty()).count() >= 2;
        });
        FlutterUi.click(root);
        Locator option = page.getByRole(com.microsoft.playwright.options.AriaRole.MENUITEM,
                        new Page.GetByRoleOptions().setName(optionText).setExact(true))
                .or(page.getByText(optionText, new Page.GetByTextOptions().setExact(true)))
                .last();
        option.waitFor();
        FlutterUi.click(option);
    }
}

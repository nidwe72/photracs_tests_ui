package photracs.tests.ui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Used-market prices (lens model update B5, V0040 / V0041; lenses.md L18.16,
 * L18.19): the price table on the model form, a price added there and
 * deleted again, and the Sources list in its own menu group. Facts from the
 * snapshot (V0040): model 2361 "Elmarit-R 35 mm f/2,8" with one price
 * 300–550 USD of 2026-12-07 from the thelensdb page "Leitz Wetzlar
 * Elmarit-R 35mm F/2.8 [III]" (a variant entry, so with that name as
 * version text); 3,765 sources.
 */
@UiTest
@Order(113)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class MarketPricesTest {

    private static final String FORM = "lensModelForm";
    private static final String TABLE = "marketPrices";
    private static final int MODEL = 2361;
    private static final String PAGE = "Leitz Wetzlar Elmarit-R 35mm F/2.8 [III]";

    @BeforeAll
    void openApp(Page page) {
        FlutterUi.open(page);
    }

    private static int savedId(String body) {
        JsonObject result = JsonParser.parseString(body).getAsJsonObject()
                .getAsJsonObject("data").getAsJsonObject("saveDataFormData");
        assertTrue(result.get("success").getAsBoolean(), body);
        return result.getAsJsonObject("data").get("entityId").getAsInt();
    }

    @Test
    @Order(1)
    void theModelShowsItsPriceAndAPriceIsAddedAndDeleted(Page page) {
        EntityList models = EntityList.open(page, "lensModels");
        models.filter("name", "Elmarit-R 35 mm f/2,8");
        EntityForm model = models.edit(MODEL, FORM);
        FormGrid prices = model.grid(TABLE);
        page.waitForCondition(() -> prices.rowCount("low") == 1);
        String row = prices.rowIds("low").get(0);
        assertEquals("2026-12-07", prices.cellText(row, "priceDate"));
        assertEquals("300", prices.cellText(row, "low"));
        assertEquals("550", prices.cellText(row, "high"));
        assertEquals("USD", prices.cellText(row, "currency"));
        assertEquals(PAGE, prices.cellText(row, "versionText"));
        assertEquals(PAGE, prices.cellText(row, "source.title"));

        EntityForm price = prices.add("lensMarketPriceForm");
        assertTrue(price.field("model").isLocked(), "the parent reference, set by the server");
        price.field("low").fill("250");
        price.field("high").fill("400");
        price.field("currency").fill("EUR");
        price.field("priceDate").fill("2026-12-17");
        int id = savedId(price.save());

        FormGrid after = EntityForm.current(page, FORM).grid(TABLE);
        page.waitForCondition(() -> after.rowIds("low").contains(String.valueOf(id)));
        assertEquals("EUR", after.cellText(id, "currency"));
        assertEquals(2, after.rowCount("low"));
        String body = after.deleteRow(id);
        assertFalse(body.contains("\"errors\""), body);
        page.waitForCondition(() -> !after.rowIds("low").contains(String.valueOf(id)));
        EntityForm.current(page, FORM).back(0);
        EntityList.current(page, "lensModels").filter("name", "");
    }

    @Test
    @Order(2)
    void theSourcesListShowsTheThelensdbPages(Page page) {
        EntityList sources = EntityList.open(page, "sources");
        assertEquals(3874, sources.total()); // 3,765 of V0040 + 109 of V0044 (B2)
        sources.filter("title", PAGE);
        String id = sources.rowIds("link").get(0);
        assertEquals("DATABASE", sources.cellText(id, "kind"));
        EntityForm source = sources.edit(id, "sourceForm");
        assertEquals(PAGE, source.field("title").value());
        assertEquals("DATABASE", source.field("kind").value());
        source.back(0);
        EntityList.current(page, "sources").filter("title", "");
    }
}

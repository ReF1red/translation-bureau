package bureau.android;

import com.google.gson.JsonParser;

import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

import bureau.android.model.TranslationOrder;
import bureau.android.model.TranslationOrder.Status;
import bureau.android.net.BureauApi;
import bureau.android.util.OrderText;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import static org.junit.Assert.*;

public class OrderTest {
    @Test
    public void fieldsUseRussianDateAndPrice() {
        assertEquals("29.02.2028", OrderText.date("2028-02-29"));
        assertThrows(DateTimeParseException.class, () -> LocalDate.parse("29.02.2027", OrderText.DATE));
        assertEquals("120,50 ₽", OrderText.price(new BigDecimal("120.5")));
    }

    @Test
    public void tagsSkipBlanksAndDuplicates() {
        assertEquals(List.of("Договор", "Акт"), OrderText.tags(" Договор | | Акт | Договор "));
        assertTrue(OrderText.tags("").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> OrderText.tags("а".repeat(65)));
    }

    @Test
    public void statusesAndArchiveRestrictEditing() {
        TranslationOrder order = new TranslationOrder();
        order.status = Status.NEW;
        assertTrue(order.editable());
        assertArrayEquals(new Status[]{Status.NEW, Status.IN_PROGRESS, Status.CANCELLED}, order.status.allowed());
        order.status = Status.IN_PROGRESS;
        assertArrayEquals(new Status[]{Status.IN_PROGRESS, Status.COMPLETED, Status.CANCELLED}, order.status.allowed());
        order.archived = true;
        assertFalse(order.editable());
        order.archived = false;
        order.status = Status.CANCELLED;
        assertFalse(order.editable());
        order.status = Status.COMPLETED;
        assertFalse(order.editable());
    }

    private BureauApi api(MockWebServer server) {
        return new Retrofit.Builder().baseUrl(server.url("/api/"))
                .addConverterFactory(GsonConverterFactory.create()).build().create(BureauApi.class);
    }

    @Test
    public void sendsSearchFiltersAndPageTogether() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.enqueue(new MockResponse().setBody("""
                    {"content":[{"status":"NEW","price":150.20}],"totalElements":6,"totalPages":2,"page":1}
                    """));
            var filters = Map.of("q", "Акт №3 & 4", "urgent", "true", "wordsOp", "GT", "words", "200");
            var page = api(server).orders(filters, 1, 5).execute().body();
            assertEquals(6, page.totalElements);
            assertEquals(Status.NEW, page.content.get(0).status);
            assertEquals("Новый", page.content.get(0).status.toString());
            assertEquals(new BigDecimal("150.20"), page.content.get(0).price);
            var url = server.takeRequest().getRequestUrl();
            assertEquals("/api/orders", url.encodedPath());
            assertEquals("1", url.queryParameter("page"));
            assertEquals("5", url.queryParameter("size"));
            filters.forEach((key, value) -> assertEquals(value, url.queryParameter(key)));
        }
    }

    @Test
    public void changesIncludeCurrentVersion() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.enqueue(new MockResponse().setResponseCode(409));
            BureauApi api = api(server);
            TranslationOrder.Input input = new TranslationOrder.Input();
            input.version = 0L;
            input.status = Status.IN_PROGRESS;
            assertEquals(409, api.updateOrder("abc", input).execute().code());
            var edit = server.takeRequest();
            assertEquals("PUT", edit.getMethod());
            var data = JsonParser.parseString(edit.getBody().readUtf8()).getAsJsonObject();
            assertEquals(0, data.get("version").getAsLong());
            assertEquals("IN_PROGRESS", data.get("status").getAsString());

            for (int i = 0; i < 3; i++) server.enqueue(new MockResponse().setResponseCode(204));
            api.archiveOrder("abc", 1).execute();
            api.restoreOrder("abc", 2).execute();
            api.deleteOrder("abc", 4).execute();
            assertEquals("/api/orders/abc?version=1", server.takeRequest().getPath());
            assertEquals("/api/orders/abc/restore?version=2", server.takeRequest().getPath());
            assertEquals("/api/orders/abc/permanent?version=4", server.takeRequest().getPath());
        }
    }
}

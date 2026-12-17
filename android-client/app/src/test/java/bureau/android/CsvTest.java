package bureau.android;

import com.google.gson.Gson;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import bureau.android.model.OrderCsv;
import bureau.android.net.BureauApi;
import bureau.android.util.CsvFiles;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import static org.junit.Assert.*;

public class CsvTest {
    @Test
    public void rejectsEmptyAndOversizedCsv() {
        assertThrows(IllegalArgumentException.class, () -> CsvFiles.upload(new ByteArrayInputStream(new byte[0])));
        assertThrows(IllegalArgumentException.class, () ->
                CsvFiles.upload(new ByteArrayInputStream(new byte[1_048_577])));
    }

    @Test
    public void confirmationRequiresValidRowsAndPreviewId() {
        OrderCsv.Preview preview = new OrderCsv.Preview();
        preview.validRows = 1;
        assertFalse(preview.canApply());
        preview.previewId = "test";
        preview.invalidRows = 1;
        assertFalse(preview.canApply());
        preview.invalidRows = 0;
        assertTrue(preview.canApply());
        assertEquals("{\"previewId\":\"test\"}", new Gson().toJson(new OrderCsv.Apply(preview.previewId)));
    }

    @Test
    public void importAndExportKeepUtf8AndUseServerParameters() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            BureauApi api = new Retrofit.Builder().baseUrl(server.url("/api/"))
                    .addConverterFactory(GsonConverterFactory.create()).build().create(BureauApi.class);
            String csv = "orderNumber,title\r\nTR-25,Договор\r\n";
            server.enqueue(new MockResponse().setBody(csv));
            var output = new ByteArrayOutputStream();
            try (var body = api.exportOrders(Map.of("q", "Договор")).execute().body()) {
                CsvFiles.copy(body.byteStream(), output);
            }
            assertEquals(csv, output.toString(StandardCharsets.UTF_8));
            var url = server.takeRequest().getRequestUrl();
            assertEquals("/api/orders/export", url.encodedPath());
            assertEquals("Договор", url.queryParameter("q"));
            assertNull(url.queryParameter("page"));

            server.enqueue(new MockResponse().setBody("""
                    {"previewId":"ticket","validRows":1,"invalidRows":0,"errors":[]}
                    """));
            var part = CsvFiles.upload(new ByteArrayInputStream(output.toByteArray()));
            assertTrue(api.previewCsv(part, OrderCsv.Mode.UPSERT).execute().body().canApply());
            var request = server.takeRequest();
            assertEquals("/api/orders/import/preview?mode=UPSERT", request.getPath());
            String multipart = request.getBody().readUtf8();
            assertTrue(multipart.contains("name=\"file\""));
            assertTrue(multipart.contains(csv));
        }
    }
}

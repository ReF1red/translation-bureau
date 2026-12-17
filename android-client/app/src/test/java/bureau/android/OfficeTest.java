package bureau.android;

import com.google.gson.Gson;
import org.junit.Test;

import bureau.android.model.Analytics;
import bureau.android.model.Bulk;
import bureau.android.model.OrderNote;
import bureau.android.model.TranslationOrder;

import static org.junit.Assert.*;

public class OfficeTest {
    private final Gson gson = new Gson();

    @Test
    public void summaryUnderstandsServerGroups() {
        Analytics summary = gson.fromJson("""
                {"total":3,"byClient":[{"name":"Иван","count":3}],
                 "byStatus":{"NEW":1,"IN_PROGRESS":2},"byDeadlineState":{"OVERDUE":2}}
                """, Analytics.class);
        assertEquals(3L, summary.byClient.get(0).count);
        assertEquals(2L, summary.byStatus.get(TranslationOrder.Status.IN_PROGRESS).longValue());
        assertEquals(2L, summary.byDeadlineState.get(TranslationOrder.DeadlineState.OVERDUE).longValue());
    }

    @Test
    public void pinnedNoteSendsOnlyBodyAndFlag() {
        var note = new OrderNote.Input("Договор", true);
        assertEquals("{\"body\":\"Договор\",\"pinned\":true}", gson.toJson(note));
    }

    @Test
    public void partialBulkResultKeepsIndividualErrors() {
        var result = gson.fromJson("""
                {"succeeded":["one"],"errors":{"two":"Заказ закрыт."}}
                """, Bulk.Result.class);
        assertEquals(1, result.succeeded.size());
        assertEquals("Заказ закрыт.", result.errors.get("two"));
        assertTrue(Bulk.Action.REMOVE_TAG.needsTag());
        assertFalse(Bulk.Action.CHANGE_STATUS.needsTag());
    }
}

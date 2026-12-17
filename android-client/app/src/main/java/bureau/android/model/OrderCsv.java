package bureau.android.model;

import java.util.List;

public final class OrderCsv {
    private OrderCsv() {}

    public enum Mode { CREATE_ONLY, UPSERT }

    public static class RowError {
        public long row;
        public String message;
    }

    public static class Preview {
        public String previewId;
        public int validRows;
        public int invalidRows;
        public List<RowError> errors;

        public boolean canApply() {
            return previewId != null && !previewId.isEmpty() && validRows > 0 && invalidRows == 0;
        }
    }

    public static class Apply {
        public final String previewId;
        public Apply(String previewId) { this.previewId = previewId; }
    }

    public static class Result {
        public int created;
        public int updated;
        public int unchanged;
    }
}

package bureau.android.model;

import java.util.List;
import java.util.Map;

public final class Bulk {
    private Bulk() {}

    public enum Action {
        ARCHIVE("В архив"), RESTORE("Восстановить"), CHANGE_STATUS("Изменить статус"),
        ADD_TAG("Добавить тег"), REMOVE_TAG("Удалить тег");

        private final String label;
        Action(String label) { this.label = label; }

        @Override public String toString() { return label; }

        public boolean needsTag() { return this == ADD_TAG || this == REMOVE_TAG; }
    }

    public static class Input {
        public List<String> ids;
        public Action action;
        public TranslationOrder.Status status;
        public String tag;
    }

    public static class Result {
        public List<String> succeeded;
        public Map<String, String> errors;
    }
}

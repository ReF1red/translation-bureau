package bureau.android.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

public final class CsvFiles {
    private static final int MAX_BYTES = 1_048_576;

    private CsvFiles() {}

    public static MultipartBody.Part upload(InputStream input) throws IOException {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int count;
        while ((count = input.read(buffer)) != -1) {
            if (data.size() + count > MAX_BYTES) throw new IllegalArgumentException("CSV больше 1 МБ.");
            data.write(buffer, 0, count);
        }
        if (data.size() == 0) throw new IllegalArgumentException("Выбран пустой файл.");
        RequestBody body = RequestBody.create(data.toByteArray(), MediaType.get("text/csv"));
        return MultipartBody.Part.createFormData("file", "orders.csv", body);
    }

    public static void copy(InputStream input, OutputStream output) throws IOException {
        byte[] buffer = new byte[8192];
        int count;
        while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
    }
}

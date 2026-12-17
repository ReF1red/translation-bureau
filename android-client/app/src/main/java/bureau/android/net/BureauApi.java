package bureau.android.net;

import java.util.List;
import java.util.Map;

import bureau.android.model.Admin;
import bureau.android.model.Analytics;
import bureau.android.model.Auth;
import bureau.android.model.Bulk;
import bureau.android.model.Client;
import bureau.android.model.OrderCsv;
import bureau.android.model.OrderNote;
import bureau.android.model.TranslationOrder;
import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.QueryMap;
import retrofit2.http.Streaming;

public interface BureauApi {
    @POST("auth/login")
    Call<Auth.Tokens> login(@Body Auth.Login data);

    @POST("auth/refresh")
    Call<Auth.Tokens> refresh(@Body Auth.Refresh data);

    @GET("auth/me")
    Call<Auth.Profile> me();

    @POST("auth/change-password")
    Call<Void> changePassword(@Body Auth.PasswordChange data);

    @POST("auth/logout")
    Call<Void> logout(@Body Auth.Refresh data);

    @GET("clients")
    Call<List<Client>> clients();

    @POST("clients")
    Call<Client> createClient(@Body Client.Input data);

    @PUT("clients/{id}")
    Call<Client> updateClient(@Path("id") long id, @Body Client.Input data);

    @GET("orders")
    Call<TranslationOrder.Page> orders(@QueryMap Map<String, String> filters,
                                      @Query("page") int page, @Query("size") int size);

    @GET("orders/{id}")
    Call<TranslationOrder> order(@Path("id") String id);

    @POST("orders")
    Call<TranslationOrder> createOrder(@Body TranslationOrder.Input data);

    @PUT("orders/{id}")
    Call<TranslationOrder> updateOrder(@Path("id") String id, @Body TranslationOrder.Input data);

    @DELETE("orders/{id}")
    Call<Void> archiveOrder(@Path("id") String id, @Query("version") long version);

    @POST("orders/{id}/restore")
    Call<Void> restoreOrder(@Path("id") String id, @Query("version") long version);

    @DELETE("orders/{id}/permanent")
    Call<Void> deleteOrder(@Path("id") String id, @Query("version") long version);

    @GET("analytics/summary")
    Call<Analytics> analytics();

    @GET("orders/{id}/notes")
    Call<List<OrderNote>> notes(@Path("id") String id);

    @POST("orders/{id}/notes")
    Call<OrderNote> createNote(@Path("id") String id, @Body OrderNote.Input data);

    @PUT("orders/{id}/notes/{noteId}")
    Call<OrderNote> updateNote(@Path("id") String id, @Path("noteId") String noteId, @Body OrderNote.Input data);

    @DELETE("orders/{id}/notes/{noteId}")
    Call<Void> deleteNote(@Path("id") String id, @Path("noteId") String noteId);

    @POST("orders/bulk")
    Call<Bulk.Result> bulk(@Body Bulk.Input data);

    @Streaming
    @GET("orders/export")
    Call<ResponseBody> exportOrders(@QueryMap Map<String, String> filters);

    @Multipart
    @POST("orders/import/preview")
    Call<OrderCsv.Preview> previewCsv(@Part MultipartBody.Part file, @Query("mode") OrderCsv.Mode mode);

    @POST("orders/import/apply")
    Call<OrderCsv.Result> applyCsv(@Body OrderCsv.Apply data);

    @GET("admin/users")
    Call<Admin.Page<Admin.User>> users(@Query("page") int page, @Query("size") int size);

    @POST("admin/users")
    Call<Admin.User> createUser(@Body Admin.UserInput data);

    @PUT("admin/users/{id}")
    Call<Admin.User> updateUser(@Path("id") String id, @Body Admin.UserInput data);

    @POST("admin/users/{id}/reset-password")
    Call<Void> resetPassword(@Path("id") String id, @Body Admin.Reset data);

    @GET("admin/audit")
    Call<Admin.Page<Admin.Event>> audit(@Query("q") String query, @Query("page") int page, @Query("size") int size);
}

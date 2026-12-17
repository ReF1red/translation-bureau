package bureau.android.net;

import java.util.List;
import java.util.Map;

import bureau.android.model.Auth;
import bureau.android.model.Client;
import bureau.android.model.TranslationOrder;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.QueryMap;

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
}

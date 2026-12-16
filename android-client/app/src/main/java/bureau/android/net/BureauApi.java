package bureau.android.net;

import bureau.android.model.Auth;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;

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
}

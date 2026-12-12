package com.q17pd.lostfound.api;

import java.util.List;

import okhttp3.MultipartBody;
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
import retrofit2.http.PATCH;
import com.q17pd.lostfound.UserListItem;

public interface ApiService {

    @GET("users")
    Call<List<UserListItem>> getUsers();
    @POST("login")
    Call<LoginResponse> login(@Body LoginRequest request);

    @POST("users")
    Call<StatusResponse> register(@Body Requests.Register request);

    @GET("users/{id}")
    Call<UserResponse> getUser(@Path("id") int id);

    @PUT("users/{id}")
    Call<StatusResponse> editName(@Path("id") int id, @Body Requests.EditName request);

    @PUT("users/{id}/additional-info")
    Call<StatusResponse> editContact(@Path("id") int id, @Body Requests.EditContact request);

    @PUT("users/{id}/password")
    Call<StatusResponse> editPassword(@Path("id") int id, @Body Requests.EditPassword request);

    @Multipart
    @PUT("users/{id}/avatar")
    Call<StatusResponse> editAvatar(@Path("id") int id, @Part MultipartBody.Part image);

    @DELETE("users/{id}")
    Call<StatusResponse> deleteUser(@Path("id") int id);

    @GET("ads")
    Call<List<AdDto>> getAds();
    @Multipart
    @POST("ads")
    Call<StatusResponse> createAd(@Part List<MultipartBody.Part> parts);
    @Multipart
	@PATCH("ads/{id}")
	Call<StatusResponse> editAd(@Path("id") int id, @Part List<MultipartBody.Part> parts);

    @DELETE("ads/{id}")
    Call<StatusResponse> deleteAd(@Path("id") int id, @Query("owner") int owner);
}
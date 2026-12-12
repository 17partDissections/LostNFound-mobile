package com.q17pd.lostfound;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.q17pd.lostfound.api.ApiClient;
import com.q17pd.lostfound.api.UserResponse;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class UserCache {

    public interface Listener {
        void onUser(@Nullable User user);
    }

    private static final Map<Integer, User> CACHE = new HashMap<>();

    private UserCache() { }

    public static void get(int id, Listener listener) {
        User cached = CACHE.get(id);
        if (cached != null) {
            listener.onUser(cached);
            return;
        }
        ApiClient.get().getUser(id).enqueue(new Callback<UserResponse>() {
            @Override
            public void onResponse(@NonNull Call<UserResponse> call, @NonNull Response<UserResponse> response) {
                UserResponse body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getUser() != null) {
                    CACHE.put(id, body.getUser());
                    listener.onUser(body.getUser());
                } else {
                    listener.onUser(null);
                }
            }

            @Override
            public void onFailure(@NonNull Call<UserResponse> call, @NonNull Throwable t) {
                listener.onUser(null);
            }
        });
    }

    public static void forget(int id) {
        CACHE.remove(id);
    }
}
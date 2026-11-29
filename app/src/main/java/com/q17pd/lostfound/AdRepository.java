package com.q17pd.lostfound;

import androidx.annotation.NonNull;

import com.q17pd.lostfound.api.AdDto;
import com.q17pd.lostfound.api.ApiClient;
import com.q17pd.lostfound.api.ApiErrors;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
public class AdRepository {

    private static final Locale RU = Locale.forLanguageTag("ru");

    public interface Listener {
        void onLoaded(List<Ad> ads);
        void onError(String message);
    }
    public static void load(Listener listener) {
        ApiClient.get().getAds().enqueue(new Callback<List<AdDto>>() {
            @Override
            public void onResponse(@NonNull Call<List<AdDto>> call, @NonNull Response<List<AdDto>> response) {
                List<AdDto> body = response.body();
                if (!response.isSuccessful() || body == null) {
                    listener.onError(ApiErrors.forCode(response.code(), "Не удалось загрузить объявления"));
                    return;
                }

                List<Ad> result = new ArrayList<>();
                for (AdDto dto : body) {
                    if (!dto.isArchived()) result.add(Ad.from(dto));
                }
                Collections.sort(result, (a, b) -> Integer.compare(b.getId(), a.getId()));
                listener.onLoaded(result);
            }

            @Override
            public void onFailure(@NonNull Call<List<AdDto>> call, @NonNull Throwable t) {
                listener.onError("Нет соединения с сервером");
            }
        });
    }
    public static List<Ad> filter(List<Ad> all, String query) {
        String q = query == null ? "" : query.trim().toLowerCase(RU);
        if (q.isEmpty()) return new ArrayList<>(all);
        List<Ad> result = new ArrayList<>();
        for (Ad ad : all) {
            if (ad.getTitle().toLowerCase(RU).contains(q)
                    || ad.getDescription().toLowerCase(RU).contains(q)
                    || ad.getLocation().toLowerCase(RU).contains(q)) {
                result.add(ad);
            }
        }
        return result;
    }
}
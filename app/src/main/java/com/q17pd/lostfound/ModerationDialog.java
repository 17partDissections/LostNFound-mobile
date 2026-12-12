package com.q17pd.lostfound;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.q17pd.lostfound.api.ApiClient;
import com.q17pd.lostfound.api.ApiErrors;
import com.q17pd.lostfound.api.StatusResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class ModerationDialog {

    private ModerationDialog() { }

    public static void show(Fragment host, Ad ad, Runnable onDeleted) {
        Context ctx = host.requireContext();
        String info = "«" + ad.getTitle() + "»\n"
                + "Автор: id " + ad.getOwnerId() + "\n"
                + "Контакт: " + ad.getContact() + "\n"
                + "Дата: " + ad.getDate();

        new MaterialAlertDialogBuilder(ctx)
                .setTitle("Модерация")
                .setMessage(info)
                .setNegativeButton("Закрыть", null)
                .setPositiveButton("Удалить объявление", (d, w) -> confirm(host, ad, onDeleted))
                .show();
    }

    private static void confirm(Fragment host, Ad ad, Runnable onDeleted) {
        new MaterialAlertDialogBuilder(host.requireContext())
                .setTitle("Удалить объявление?")
                .setMessage("«" + ad.getTitle() + "» будет удалено у автора без возможности восстановления.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (d, w) -> delete(host, ad, onDeleted))
                .show();
    }

    private static void delete(Fragment host, Ad ad, Runnable onDeleted) {
        ApiClient.get().deleteAd(ad.getId(), ad.getOwnerId()).enqueue(new Callback<StatusResponse>() {
            @Override
            public void onResponse(@NonNull Call<StatusResponse> call, @NonNull Response<StatusResponse> response) {
                StatusResponse body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess()) {
                    Msg.show(host.getActivity(), "Объявление удалено");
                    if (host.isAdded()) onDeleted.run();
                } else if (response.isSuccessful() && body != null) {
                    Msg.show(host.getActivity(), "Сервер: " + body.getMessage());
                } else {
                    Msg.show(host.getActivity(), ApiErrors.forCode(response.code(), "Не удалось удалить объявление"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<StatusResponse> call, @NonNull Throwable t) {
                Msg.show(host.getActivity(), "Нет соединения с сервером");
            }
        });
    }
}
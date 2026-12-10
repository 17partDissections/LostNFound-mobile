package com.q17pd.lostfound;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.imageview.ShapeableImageView;
import com.q17pd.lostfound.api.ApiClient;
import com.q17pd.lostfound.api.UserResponse;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class AdContactDialog {
    private static final Map<Integer, User> CACHE = new HashMap<>();
    private AdContactDialog() { }
    public static void show(Fragment host, Ad ad) {
        Context ctx = host.requireContext();
        View v = LayoutInflater.from(ctx).inflate(R.layout.dialog_ad_contact, null);
        TextView tvName = v.findViewById(R.id.tvDlgName);
        TextView tvContact = v.findViewById(R.id.tvDlgContact);
        ShapeableImageView ivAvatar = v.findViewById(R.id.ivDlgAvatar);
        View btnCall = v.findViewById(R.id.btnDlgCall);

        tvContact.setText(ad.getContact());
        btnCall.setVisibility(ad.isPhoneContact() ? View.VISIBLE : View.GONE);

        AlertDialog dialog = new MaterialAlertDialogBuilder(ctx).setView(v).create();

        btnCall.setOnClickListener(x -> {
            host.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + ad.getDialNumber())));
            dialog.dismiss();
        });
        v.findViewById(R.id.btnDlgCopy).setOnClickListener(x -> {
            ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("contact", ad.getContact()));
            dialog.dismiss();
            Msg.show(host.getActivity(), "Контакт скопирован");
        });
        v.findViewById(R.id.btnDlgClose).setOnClickListener(x -> dialog.dismiss());
        dialog.show();
        User cached = CACHE.get(ad.getOwnerId());
        if (cached != null) {
            fill(dialog, cached, tvName, ivAvatar);
        } else {
            ApiClient.get().getUser(ad.getOwnerId()).enqueue(new Callback<UserResponse>() {
                @Override
                public void onResponse(@NonNull Call<UserResponse> call, @NonNull Response<UserResponse> response) {
                    UserResponse body = response.body();
                    if (response.isSuccessful() && body != null && body.isSuccess() && body.getUser() != null) {
                        CACHE.put(ad.getOwnerId(), body.getUser());
                        fill(dialog, body.getUser(), tvName, ivAvatar);
                    }
                }

                @Override
                public void onFailure(@NonNull Call<UserResponse> call, @NonNull Throwable t) { }
            });
        }
    }
    private static void fill(AlertDialog dialog, User user, TextView tvName, ShapeableImageView ivAvatar) {
        if (!dialog.isShowing()) return;   // окно уже закрыли
        String name = user.getFullName();
        if (!name.isEmpty()) tvName.setText(name);
        String url = user.getAvatarUrl();
        if (url != null) {
            Glide.with(ivAvatar).load(url)
                    .placeholder(R.drawable.ic_person_outline)
                    .error(R.drawable.ic_person_outline)
                    .into(ivAvatar);
        }
    }
}
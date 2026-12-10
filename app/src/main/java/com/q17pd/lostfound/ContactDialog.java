package com.q17pd.lostfound;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.q17pd.lostfound.api.ApiClient;
import com.q17pd.lostfound.api.ApiErrors;
import com.q17pd.lostfound.api.Requests;
import com.q17pd.lostfound.api.StatusResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class ContactDialog {

    private ContactDialog() { }
    public static void show(Fragment host, Runnable onChanged) {
        Context ctx = host.requireContext();
        Context app = ctx.getApplicationContext();
        View v = LayoutInflater.from(ctx).inflate(R.layout.dialog_contact_settings, null);

        TextView tvPhone = v.findViewById(R.id.tvCsPhone);
        MaterialCheckBox cb = v.findViewById(R.id.cbCsUseExtra);
        EditText et = v.findViewById(R.id.etCsContact);
        MaterialButton ok = v.findViewById(R.id.btnCsOk);

        String savedExtra = Session.getExtraContact(ctx);
        tvPhone.setText("Без галочки указывается телефон: +" + Session.getPhone(ctx));
        et.setText(savedExtra);
        boolean useExtra = Session.useExtraContact(ctx) && !savedExtra.isEmpty();
        cb.setChecked(useExtra);
        et.setVisibility(useExtra ? View.VISIBLE : View.GONE);
        cb.setOnCheckedChangeListener((b, checked) -> et.setVisibility(checked ? View.VISIBLE : View.GONE));

        AlertDialog dialog = new MaterialAlertDialogBuilder(ctx).setView(v).create();
        v.findViewById(R.id.btnCsCancel).setOnClickListener(x -> dialog.dismiss());

        ok.setOnClickListener(x -> {
            if (!cb.isChecked()) {
                Session.setUseExtraContact(app, false);
                dialog.dismiss();
                onChanged.run();
                return;
            }
            String contact = et.getText().toString().trim();
            if (contact.isEmpty()) {
                et.setError("Укажите контакт или снимите галочку");
                return;
            }
            if (contact.equals(savedExtra)) {
                Session.setUseExtraContact(app, true);
                dialog.dismiss();
                onChanged.run();
                return;
            }
            ok.setEnabled(false);
            int userId = Session.getUserId(app);
            ApiClient.get().editContact(userId, new Requests.EditContact(contact))
                    .enqueue(new Callback<StatusResponse>() {
                        @Override
                        public void onResponse(@NonNull Call<StatusResponse> call, @NonNull Response<StatusResponse> response) {
                            StatusResponse body = response.body();
                            if (response.isSuccessful() && body != null && body.isSuccess()) {
                                Session.setExtraContact(app, contact);
                                Session.setUseExtraContact(app, true);
                                dialog.dismiss();
                                if (host.isAdded()) onChanged.run();
                            } else {
                                ok.setEnabled(true);
                                et.setError(response.isSuccessful()
                                        ? "Не удалось сохранить контакт"
                                        : ApiErrors.forCode(response.code(), "Не удалось сохранить контакт"));
                            }
                        }
                        @Override
                        public void onFailure(@NonNull Call<StatusResponse> call, @NonNull Throwable t) {
                            ok.setEnabled(true);
                            et.setError("Нет соединения с сервером");
                        }
                    });
        });

        dialog.show();
    }
}
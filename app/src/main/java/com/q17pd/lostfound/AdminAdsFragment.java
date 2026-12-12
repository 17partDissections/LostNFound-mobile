package com.q17pd.lostfound;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.q17pd.lostfound.api.ApiClient;
import com.q17pd.lostfound.api.ApiErrors;
import com.q17pd.lostfound.api.StatusResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminAdsFragment extends Fragment {

    private AdminAdAdapter adapter;
    private TextView tvEmpty;
    private boolean loading = false;

    public AdminAdsFragment() {
        super(R.layout.fragment_admin_list);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tvEmpty = view.findViewById(R.id.tvAdminEmpty);
        RecyclerView rv = view.findViewById(R.id.rvAdmin);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new AdminAdAdapter(new AdminAdAdapter.Listener() {
            @Override
            public void onEdit(Ad ad) {
                openEdit(ad);
            }

            @Override
            public void onDelete(Ad ad) {
                confirmDelete(ad);
            }
        });
        rv.setAdapter(adapter);
        tvEmpty.setOnClickListener(v -> load());
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        if (loading) return;
        loading = true;
        AdRepository.load(new AdRepository.Listener() {
            @Override
            public void onLoaded(List<Ad> ads) {
                loading = false;
                if (!isAdded()) return;
                adapter.submit(ads);
                tvEmpty.setText("Объявлений нет");
                tvEmpty.setVisibility(ads.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message) {
                loading = false;
                if (!isAdded()) return;
                tvEmpty.setText(message + "\nНажмите, чтобы повторить");
                tvEmpty.setVisibility(View.VISIBLE);
            }
        });
    }

    private void openEdit(Ad ad) {
        Fragment panel = getParentFragment();
        if (panel == null) return;
        panel.getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.profile_container, EditAdFragment.newInstance(ad, true))
                .addToBackStack(null)
                .commit();
    }

    private void confirmDelete(Ad ad) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Удалить объявление?")
                .setMessage("«" + ad.getTitle() + "» (автор: id " + ad.getOwnerId() + ") будет удалено без возможности восстановления.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (d, w) -> delete(ad))
                .show();
    }

    private void delete(Ad ad) {
        ApiClient.get().deleteAd(ad.getId(), ad.getOwnerId()).enqueue(new Callback<StatusResponse>() {
            @Override
            public void onResponse(@NonNull Call<StatusResponse> call, @NonNull Response<StatusResponse> response) {
                StatusResponse body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess()) {
                    Msg.show(getActivity(), "Объявление удалено");
                    if (isAdded()) load();
                } else if (response.isSuccessful() && body != null) {
                    Msg.show(getActivity(), "Сервер: " + body.getMessage());
                } else {
                    Msg.show(getActivity(), ApiErrors.forCode(response.code(), "Не удалось удалить объявление"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<StatusResponse> call, @NonNull Throwable t) {
                Msg.show(getActivity(), "Нет соединения с сервером");
            }
        });
    }
}
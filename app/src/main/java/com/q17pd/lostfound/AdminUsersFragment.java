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

public class AdminUsersFragment extends Fragment {

    private AdminUserAdapter adapter;
    private TextView tvEmpty;
    private boolean loading = false;

    public AdminUsersFragment() {
        super(R.layout.fragment_admin_list);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tvEmpty = view.findViewById(R.id.tvAdminEmpty);
        RecyclerView rv = view.findViewById(R.id.rvAdmin);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new AdminUserAdapter(new AdminUserAdapter.Listener() {
            @Override
            public void onDetails(UserListItem user) {
                showDetails(user);
            }

            @Override
            public void onDelete(UserListItem user) {
                confirmDelete(user);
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
        ApiClient.get().getUsers().enqueue(new Callback<List<UserListItem>>() {
            @Override
            public void onResponse(@NonNull Call<List<UserListItem>> call, @NonNull Response<List<UserListItem>> response) {
                loading = false;
                if (!isAdded()) return;
                List<UserListItem> body = response.body();
                if (response.isSuccessful() && body != null) {
                    adapter.submit(body);
                    tvEmpty.setText("Пользователей нет");
                    tvEmpty.setVisibility(body.isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    showError(ApiErrors.forCode(response.code(), "Не удалось загрузить профили"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<UserListItem>> call, @NonNull Throwable t) {
                loading = false;
                if (isAdded()) showError("Нет соединения с сервером");
            }
        });
    }

    private void showError(String text) {
        tvEmpty.setText(text + "\nНажмите, чтобы повторить");
        tvEmpty.setVisibility(View.VISIBLE);
    }

    // ---------- Подробнее ----------

    private void showDetails(UserListItem item) {
        UserCache.get(item.getId(), user -> {
            if (!isAdded()) return;
            String text;
            if (user == null) {
                text = "id: " + item.getId() + "\nИмя: " + item.getFullName() + "\n\nПодробности загрузить не удалось";
            } else {
                String contact = user.getAdditionalContact().isEmpty() ? "не указан" : user.getAdditionalContact();
                text = "id: " + user.getId()
                        + "\nИмя: " + user.getName()
                        + "\nФамилия: " + user.getSurname()
                        + "\nДополнительный контакт: " + contact
                        + (Admins.isAdminId(user.getId()) ? "\n\nАдминистратор" : "");
            }
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Профиль")
                    .setMessage(text)
                    .setPositiveButton("Закрыть", null)
                    .show();
        });
    }

    // ---------- Удаление ----------

    private void confirmDelete(UserListItem user) {
        if (user.getId() == Session.getUserId(requireContext())) {
            Msg.show(getActivity(), "Свой аккаунт удаляется в настройках профиля");
            return;
        }
        if (Admins.isAdminId(user.getId())) {
            Msg.show(getActivity(), "Администратора удалить нельзя");
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Удалить профиль?")
                .setMessage("Профиль «" + user.getFullName() + "» и все его объявления будут удалены без возможности восстановления.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (d, w) -> delete(user))
                .show();
    }

    private void delete(UserListItem user) {
        ApiClient.get().deleteUser(user.getId()).enqueue(new Callback<StatusResponse>() {
            @Override
            public void onResponse(@NonNull Call<StatusResponse> call, @NonNull Response<StatusResponse> response) {
                StatusResponse body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess()) {
                    UserCache.forget(user.getId());
                    Msg.show(getActivity(), "Профиль удалён");
                    if (isAdded()) load();
                } else if (response.isSuccessful() && body != null) {
                    Msg.show(getActivity(), "Сервер: " + body.getMessage());
                } else {
                    Msg.show(getActivity(), ApiErrors.forCode(response.code(), "Не удалось удалить профиль"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<StatusResponse> call, @NonNull Throwable t) {
                Msg.show(getActivity(), "Нет соединения с сервером");
            }
        });
    }
}
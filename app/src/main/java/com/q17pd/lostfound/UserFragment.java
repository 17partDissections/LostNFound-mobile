package com.q17pd.lostfound;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.imageview.ShapeableImageView;
import com.q17pd.lostfound.api.ApiClient;
import com.q17pd.lostfound.api.ApiErrors;
import com.q17pd.lostfound.api.UserResponse;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
public class UserFragment extends Fragment {

    private TextView tvName, tvContact, tvAdsTitle, tvAdsEmpty;
    private ShapeableImageView ivAvatar;
    private MyAdAdapter adapter;

    public UserFragment() {
        super(R.layout.fragment_user);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvName = view.findViewById(R.id.tvUserName);
        tvContact = view.findViewById(R.id.tvUserContact);
        tvAdsTitle = view.findViewById(R.id.tvMyAdsTitle);
        tvAdsEmpty = view.findViewById(R.id.tvMyAdsEmpty);
        ivAvatar = view.findViewById(R.id.ivUserAvatar);

        adapter = new MyAdAdapter(this::openEdit);
        RecyclerView rv = view.findViewById(R.id.rvMyAds);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        ImageButton btnSettings = view.findViewById(R.id.btnSettings);
        btnSettings.setOnClickListener(v -> getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.profile_container, new SettingsFragment())
                .addToBackStack(null)
                .commit());

        view.findViewById(R.id.btnLogout).setOnClickListener(v -> {
            Session.logout(requireContext());
            Toast.makeText(requireContext(), "Вы вышли из системы", Toast.LENGTH_SHORT).show();
            Fragment parent = getParentFragment();
            if (parent instanceof ProfileFragment) ((ProfileFragment) parent).updateUi();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!Session.isLoggedIn(requireContext())) return;
        showContact();
        loadProfile();
        loadMyAds();
    }

    private void showContact() {
        tvContact.setText("контакт в объявлениях: " + Session.adContact(requireContext()));
    }

    // ---------- Профиль ----------

    private void loadProfile() {
        int myId = Session.getUserId(requireContext());
        ApiClient.get().getUser(myId).enqueue(new Callback<UserResponse>() {
            @Override
            public void onResponse(@NonNull Call<UserResponse> call, @NonNull Response<UserResponse> response) {
                if (!isAdded()) return;
                UserResponse body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getUser() != null) {
                    User user = body.getUser();
                    Session.setExtraContact(requireContext(), user.getAdditionalContact());
                    tvName.setText(user.getFullName());
                    showContact();

                    String url = user.getAvatarUrl();
                    if (url != null) {
                        Glide.with(UserFragment.this).load(url)
                                .placeholder(R.drawable.ic_person_outline)
                                .error(R.drawable.ic_person_error)
                                .into(ivAvatar);
                    } else {
                        ivAvatar.setImageResource(R.drawable.ic_person_outline);
                    }
                } else {
                    toast(ApiErrors.forCode(response.code(), "Не удалось загрузить профиль"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<UserResponse> call, @NonNull Throwable t) {
                if (isAdded()) toast("Нет соединения с сервером");
            }
        });
    }

    // ---------- Мои объявления ----------

    private void loadMyAds() {
        final int myId = Session.getUserId(requireContext());
        AdRepository.load(new AdRepository.Listener() {
            @Override
            public void onLoaded(List<Ad> ads) {
                if (!isAdded()) return;
                List<Ad> mine = new ArrayList<>();
                for (Ad ad : ads) {
                    if (ad.getOwnerId() == myId) mine.add(ad);
                }
                adapter.setItems(mine);
                tvAdsTitle.setText("Мои объявления (" + mine.size() + " шт):");
                tvAdsEmpty.setText("У вас пока нет объявлений. Добавьте первое во вкладке «+».");
                tvAdsEmpty.setVisibility(mine.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                tvAdsEmpty.setText(message);
                tvAdsEmpty.setVisibility(View.VISIBLE);
            }
        });
    }

    private void openEdit(Ad ad) {
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.profile_container, EditAdFragment.newInstance(ad))
                .addToBackStack(null)
                .commit();
    }

    private void toast(String text) {
        if (getContext() != null) Toast.makeText(getContext(), text, Toast.LENGTH_SHORT).show();
    }
}
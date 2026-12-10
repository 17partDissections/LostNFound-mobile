package com.q17pd.lostfound;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

public class ProfileFragment extends Fragment {
    private LinearLayout layoutGuest;
    private FrameLayout layoutUser;

    public ProfileFragment() {
        super(R.layout.fragment_profile);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        layoutGuest = view.findViewById(R.id.layoutGuest);
        layoutUser = view.findViewById(R.id.layoutUser);
        Button btnSignIn = view.findViewById(R.id.btnSignIn);
        Button btnSignUp = view.findViewById(R.id.btnSignUp);
        btnSignIn.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AuthActivity.class)));
        btnSignUp.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AuthActivity.class);
            intent.putExtra(AuthActivity.EXTRA_OPEN_REGISTER, true);
            startActivity(intent);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        updateUi();
    }

    public void updateUi() {
        if (!isAdded() || getView() == null) return;

        boolean logged = Session.isLoggedIn(requireContext());
        layoutGuest.setVisibility(logged ? View.GONE : View.VISIBLE);
        layoutUser.setVisibility(logged ? View.VISIBLE : View.GONE);

        FragmentManager fm = getChildFragmentManager();
        if (fm.isStateSaved()) return;
        Fragment current = fm.findFragmentById(R.id.profile_container);

        if (logged) {
            if (current == null) {
                fm.beginTransaction()
                        .setReorderingAllowed(true)
                        .replace(R.id.profile_container, new UserFragment())
                        .commit();
            }
        } else {
            // Вышли из аккаунта: убираем все страницы профиля
            fm.popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
            Fragment left = fm.findFragmentById(R.id.profile_container);
            if (left != null) {
                fm.beginTransaction().remove(left).commitNowAllowingStateLoss();
            }
        }
    }
}
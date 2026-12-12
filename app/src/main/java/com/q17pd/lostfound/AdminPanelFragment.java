package com.q17pd.lostfound;

import android.os.Bundle;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButtonToggleGroup;

public class AdminPanelFragment extends Fragment {

    private static final String KEY_TAB = "admin_tab";
    private int tab = 0;
    private OnBackPressedCallback backCallback;

    public AdminPanelFragment() {
        super(R.layout.fragment_admin_panel);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Если открыли не админ, сразу выходим
        if (!Admins.isAdmin(requireContext())) {
            view.post(this::goBack);
            return;
        }
        if (savedInstanceState != null) tab = savedInstanceState.getInt(KEY_TAB, 0);

        view.findViewById(R.id.btnBack).setOnClickListener(v -> goBack());
        backCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                goBack();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), backCallback);

        MaterialButtonToggleGroup group = view.findViewById(R.id.toggleTabs);
        group.check(tab == 0 ? R.id.btnTabAds : R.id.btnTabUsers);
        if (getChildFragmentManager().findFragmentById(R.id.admin_container) == null) {
            showTab(tab);
        }
        group.addOnButtonCheckedListener((g, checkedId, isChecked) -> {
            if (!isChecked) return;
            int newTab = checkedId == R.id.btnTabAds ? 0 : 1;
            if (newTab != tab) showTab(newTab);
        });
    }

    private void showTab(int newTab) {
        tab = newTab;
        getChildFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.admin_container, newTab == 0 ? new AdminAdsFragment() : new AdminUsersFragment())
                .commit();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_TAB, tab);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (backCallback != null) backCallback.setEnabled(true);
    }

    @Override
    public void onPause() {
        super.onPause();
        if (backCallback != null) backCallback.setEnabled(false);
    }

    private void goBack() {
        if (isAdded()) getParentFragmentManager().popBackStack();
    }
}
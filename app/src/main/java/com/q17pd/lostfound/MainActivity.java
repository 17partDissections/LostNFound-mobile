package com.q17pd.lostfound;

import android.os.Bundle;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;

public class MainActivity extends AppCompatActivity {
    private static final int PAGE_FEED = 0;
    private static final int PAGE_ADD = 1;
    private static final int PAGE_PROFILE = 2;
    private TabLayout tabLayout;
    private ViewPager2 pager;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        View root = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        tabLayout = findViewById(R.id.myTabLayout);
        pager = findViewById(R.id.pager);
        // Страницы листаются свайпом влево и вправо, решил что так будет удобнее
        pager.setAdapter(new FragmentStateAdapter(this) {
            @Override
            public Fragment createFragment(int position) {
                switch (position) {
                    case PAGE_ADD:
                        return new AddFragment();
                    case PAGE_PROFILE:
                        return new ProfileFragment();
                    default:
                        return new FeedFragment();
                }
            }

            @Override
            public int getItemCount() {
                return 3;
            }
        });
        // Все три страницы остаются в памяти: введённый текст в форме не пропадает при листании!
        pager.setOffscreenPageLimit(2);
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                TabLayout.Tab tab = tabLayout.getTabAt(position);
                if (tab != null && !tab.isSelected()) tab.select();
            }
        });
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                int target = tab.getPosition();
                boolean smooth = Math.abs(target - pager.getCurrentItem()) == 1;
                pager.setCurrentItem(target, smooth);
            }
            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }
            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (pager.getCurrentItem() == PAGE_PROFILE) {
                    Fragment profile = getSupportFragmentManager().findFragmentByTag("f" + PAGE_PROFILE);
                    if (profile != null && profile.getChildFragmentManager().getBackStackEntryCount() > 0) {
                        profile.getChildFragmentManager().popBackStack();
                        return;
                    }
                }
                if (pager.getCurrentItem() != PAGE_FEED) {
                    pager.setCurrentItem(PAGE_FEED);
                    return;
                }
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
            }
        });
    }
    public void openFeed() {
        pager.setCurrentItem(PAGE_FEED);
    }
}
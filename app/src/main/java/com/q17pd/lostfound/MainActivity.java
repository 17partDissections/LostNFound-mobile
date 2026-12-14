package com.q17pd.lostfound;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.os.Bundle;
import android.view.View;
import android.view.animation.PathInterpolator;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;

public class MainActivity extends AppCompatActivity {
    private static final int PAGE_FEED = 0;
    private static final int PAGE_ADD = 1;
    private static final int PAGE_PROFILE = 2;
    private TabLayout tabLayout;
    private ViewPager2 pager;
    private ValueAnimator pageAnimator;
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

        View inner = pager.getChildAt(0);
        if (inner instanceof RecyclerView) inner.setOverScrollMode(View.OVER_SCROLL_NEVER);

        pager.setPageTransformer((page, position) -> {
            float a = Math.min(Math.abs(position), 1f);
            page.setAlpha(1f - 0.5f * a);
            float scale = 1f - 0.05f * a;
            page.setScaleX(scale);
            page.setScaleY(scale);
        });
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                if (pager.isFakeDragging()) return;
                TabLayout.Tab tab = tabLayout.getTabAt(position);
                if (tab != null && !tab.isSelected()) tab.select();
            }
        });
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                smoothTo(tab.getPosition());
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
                    smoothTo(PAGE_FEED);
                    return;
                }
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
            }
        });
    }
    public void openFeed() {
        smoothTo(PAGE_FEED);
    }

    private void smoothTo(int target) {
        int current = pager.getCurrentItem();
        if (target == current || pager.getWidth() == 0) {
            return;
        }
        if (pageAnimator != null) pageAnimator.cancel();
        if (!pager.beginFakeDrag()) {
            pager.setCurrentItem(target, true);
            return;
        }
        final int distance = (target - current) * pager.getWidth();
        final int[] done = {0};
        pageAnimator = ValueAnimator.ofInt(0, distance);
        pageAnimator.setDuration(300 + 80L * (Math.abs(target - current) - 1));
        pageAnimator.setInterpolator(new PathInterpolator(0.2f, 0f, 0f, 1f));
        pageAnimator.addUpdateListener(a -> {
            int value = (int) a.getAnimatedValue();
            pager.fakeDragBy(-(value - done[0]));
            done[0] = value;
        });
        pageAnimator.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled;

            @Override
            public void onAnimationCancel(Animator animation) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (pager.isFakeDragging()) pager.endFakeDrag();
                pageAnimator = null;
                // Синхронизируем нижнюю вкладку с итоговой страницей
                TabLayout.Tab tab = tabLayout.getTabAt(pager.getCurrentItem());
                if (tab != null && !tab.isSelected()) tab.select();
            }
        });
        pageAnimator.start();
    }
}
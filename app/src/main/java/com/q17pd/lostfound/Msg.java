package com.q17pd.lostfound;

import android.app.Activity;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.snackbar.Snackbar;

public final class Msg {

    private Msg() { }

    public static void show(@Nullable Activity activity, String text) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        View root = activity.findViewById(R.id.main);
        if (root == null) root = activity.findViewById(android.R.id.content);
        if (root == null) return;
        Snackbar bar = Snackbar.make(root, text, Snackbar.LENGTH_SHORT);
        View tabs = activity.findViewById(R.id.myTabLayout);
        if (tabs != null && tabs.isShown()) bar.setAnchorView(tabs);
        bar.setBackgroundTint(MaterialColors.getColor(root, com.google.android.material.R.attr.colorSurfaceVariant));
        bar.setTextColor(MaterialColors.getColor(root, com.google.android.material.R.attr.colorOnSurface));
        TextView tv = bar.getView().findViewById(com.google.android.material.R.id.snackbar_text);
        if (tv != null) tv.setMaxLines(4);

        bar.show();
    }
}
package com.q17pd.lostfound;

import android.content.Context;
import android.content.SharedPreferences;

public class Session {
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_PHONE = "phone";
    // ----------Выбор чего хочет использовать пользователь, по просьбе Андрея--------------
    private static final String KEY_USE_EXTRA = "use_extra_contact_";
    private static final String KEY_EXTRA = "extra_contact_";

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("session", Context.MODE_PRIVATE);
    }
    public static boolean isLoggedIn(Context c) {
        return getUserId(c) != -1;
    }
    public static int getUserId(Context c) {
        return prefs(c).getInt(KEY_USER_ID, -1);
    }
    public static String getPhone(Context c) {
        return prefs(c).getString(KEY_PHONE, "");
    }
    public static void login(Context c, int userId, String phone) {
        prefs(c).edit().putInt(KEY_USER_ID, userId).putString(KEY_PHONE, phone).apply();
    }
    public static void rememberId(Context c, String phone, int userId) {
        prefs(c).edit().putInt("known_" + phone, userId).apply();
    }
    public static int knownId(Context c, String phone) {
        return prefs(c).getInt("known_" + phone, -1);
    }

    // ---------- Контакт для объявлений ----------

    public static boolean useExtraContact(Context c) {
        return prefs(c).getBoolean(KEY_USE_EXTRA + getUserId(c), false);
    }
    public static void setUseExtraContact(Context c, boolean value) {
        prefs(c).edit().putBoolean(KEY_USE_EXTRA + getUserId(c), value).apply();
    }
    public static String getExtraContact(Context c) {
        return prefs(c).getString(KEY_EXTRA + getUserId(c), "");
    }
    public static void setExtraContact(Context c, String contact) {
        prefs(c).edit().putString(KEY_EXTRA + getUserId(c), contact == null ? "" : contact).apply();
    }
    public static String adContact(Context c) {
        String extra = getExtraContact(c);
        if (useExtraContact(c) && !extra.isEmpty()) return extra;
        return "+" + getPhone(c);
    }

    public static void logout(Context c) {
        SharedPreferences p = prefs(c);
        SharedPreferences.Editor e = p.edit();
        for (String key : new java.util.ArrayList<>(p.getAll().keySet())) {
            boolean keep = key.startsWith("known_")
                    || key.startsWith(KEY_USE_EXTRA)
                    || key.startsWith(KEY_EXTRA);
            if (!keep) e.remove(key);
        }
        e.apply();
    }
}
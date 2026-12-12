package com.q17pd.lostfound;

import android.content.Context;

/**
 * Временная ручная модерация: аккаунты из этого списка видят в настройках профиля кнопку «Админ панель»,
 * где можно изменять и удалять любые объявления и удалять профили. Позже это заменит Gigachat.
 */
public final class Admins {

    // idшники админских аккаунтов, через запятую
    private static final int[] ADMIN_IDS = {1,8,17};

    private Admins() { }

    public static boolean isAdmin(Context c) {
        return isAdminId(Session.getUserId(c));
    }

    public static boolean isAdminId(int userId) {
        if (userId == -1) return false;
        for (int id : ADMIN_IDS) {
            if (id == userId) return true;
        }
        return false;
    }
}
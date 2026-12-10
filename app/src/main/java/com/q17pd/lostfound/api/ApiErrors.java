package com.q17pd.lostfound.api;

public class ApiErrors {
    public static String forCode(int code, String fallback) {
        if (code == 401 || code == 403) {
            return "Сервер не принял ключ приложения (проверьте API_KEY в ApiClient)";
        }
        if (code == 413) return "Фото слишком большие для сервера (ошибка 413). Нужно увеличить лимит на сервере";
        if (code == 422) return "Сервер не принял данные запроса";
        if (code >= 500) return "Ошибка сервера, попробуйте позже";
        return fallback;
    }
}
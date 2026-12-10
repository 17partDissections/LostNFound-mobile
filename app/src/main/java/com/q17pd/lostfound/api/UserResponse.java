package com.q17pd.lostfound.api;

import com.q17pd.lostfound.User;
    public class UserResponse {
    private String status;
    private String message;
    private User user;
    public String getMessage() {
        return message;
    }
    public User getUser() {
        return user;
    }
    public boolean isSuccess() {
        return "success".equals(status);
    }
}
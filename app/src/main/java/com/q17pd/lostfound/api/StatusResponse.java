package com.q17pd.lostfound.api;

import com.google.gson.annotations.SerializedName;
public class StatusResponse {
    private String status;
    private String message;
    @SerializedName("user_id")
    private int userId;
    public int getUserId() {
        return userId;
    }
    public String getStatus() {
        return status;
    }
    public String getMessage() {
        return message;
    }
    public boolean isSuccess() {
        return "success".equals(status);
    }
}
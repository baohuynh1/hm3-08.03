package com.hrm.api.dto;

/**
 * Dung dung format de bai yeu cau:
 * { "accessToken": "eyJhbGciOiJIUz...", "type": "Bearer", "username": "admin" }
 */
public class LoginResponse {

    private String accessToken;
    private String type = "Bearer";
    private String username;

    public LoginResponse(String accessToken, String username) {
        this.accessToken = accessToken;
        this.username = username;
    }

    public String getAccessToken() { return accessToken; }
    public String getType() { return type; }
    public String getUsername() { return username; }
}

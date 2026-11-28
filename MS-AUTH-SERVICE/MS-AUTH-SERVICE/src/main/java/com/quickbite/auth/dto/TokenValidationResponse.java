package com.quickbite.auth.dto;

public class TokenValidationResponse {
    private boolean valid;
    private Long userId;
    private String email;
    private String role;
    private String message;

    public TokenValidationResponse(boolean valid, Long userId, String email, String role, String message) {
        this.valid = valid;
        this.userId = userId;
        this.email = email;
        this.role = role;
        this.message = message;
    }

    public boolean isValid() {
        return valid;
    }

    public Long getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }

    public String getMessage() {
        return message;
    }
}

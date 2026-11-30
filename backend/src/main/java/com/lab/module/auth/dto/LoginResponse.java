package com.lab.module.auth.dto;

public record LoginResponse(
        String token,
        String tokenType,
        long expiresIn,
        UserInfoVO user
) {
}

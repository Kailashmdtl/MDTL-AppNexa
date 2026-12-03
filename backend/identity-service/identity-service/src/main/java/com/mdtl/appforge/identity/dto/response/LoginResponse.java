package com.mdtl.appforge.identity.dto.response;

public record LoginResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {
}

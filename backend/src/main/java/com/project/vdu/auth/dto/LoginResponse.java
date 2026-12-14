package com.project.vdu.auth.dto;

public record LoginResponse(String accessToken, String tokenType, long expiresIn) {
}

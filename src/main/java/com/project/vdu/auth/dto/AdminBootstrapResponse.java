package com.project.vdu.auth.dto;

import com.project.vdu.user.UserRole;

public record AdminBootstrapResponse(Long id, String email, UserRole role) {
}

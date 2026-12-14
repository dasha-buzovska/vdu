package com.project.vdu.auth.dto;

import com.project.vdu.user.UserRole;

public record CurrentUserResponse(Long id, String email, UserRole role) {
}

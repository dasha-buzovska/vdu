package com.project.vdu.auth.controller;

import com.project.vdu.auth.dto.AdminBootstrapRequest;
import com.project.vdu.auth.dto.AdminBootstrapResponse;
import com.project.vdu.auth.dto.CurrentUserResponse;
import com.project.vdu.auth.dto.LoginRequest;
import com.project.vdu.auth.dto.LoginResponse;
import com.project.vdu.auth.dto.RegisterRequest;
import com.project.vdu.auth.service.AdminBootstrapService;
import com.project.vdu.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;
	private final AdminBootstrapService adminBootstrapService;

	public AuthController(AuthService authService, AdminBootstrapService adminBootstrapService) {
		this.authService = authService;
		this.adminBootstrapService = adminBootstrapService;
	}

	@PostMapping("/login")
	@ResponseStatus(HttpStatus.OK)
	public LoginResponse login(@Valid @RequestBody LoginRequest request) {
		return authService.login(request.email(), request.password());
	}

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	public LoginResponse register(@Valid @RequestBody RegisterRequest request) {
		return authService.register(request.email(), request.password());
	}

	@GetMapping("/me")
	public CurrentUserResponse currentUser(@AuthenticationPrincipal Jwt jwt) {
		return authService.getCurrentUser(jwt.getSubject());
	}

	@PostMapping("/bootstrap-admin")
	@ResponseStatus(HttpStatus.CREATED)
	public AdminBootstrapResponse createAdmin(
			@RequestHeader(name = "X-Admin-Bootstrap-Token", required = false) String bootstrapToken,
			@Valid @RequestBody AdminBootstrapRequest request) {
		return adminBootstrapService.createAdmin(bootstrapToken, request.email(), request.password());
	}
}

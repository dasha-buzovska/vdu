package com.project.vdu.auth.service;

import com.project.vdu.auth.dto.AdminBootstrapResponse;
import com.project.vdu.user.User;
import com.project.vdu.user.UserRepository;
import com.project.vdu.user.UserRole;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
public class AdminBootstrapService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final String configuredToken;

	public AdminBootstrapService(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			@Value("${ADMIN_BOOTSTRAP_TOKEN:}") String configuredToken) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.configuredToken = configuredToken;
	}

	@Transactional
	public AdminBootstrapResponse createAdmin(String suppliedToken, String email, String password) {
		if (!isValidToken(suppliedToken)) {
			throw new InvalidBootstrapTokenException();
		}

		if (userRepository.existsByRole(UserRole.ADMIN)) {
			throw new AdminAlreadyExistsException();
		}

		User admin = userRepository.saveAndFlush(
				new User(email, passwordEncoder.encode(password), UserRole.ADMIN));
		return new AdminBootstrapResponse(admin.getId(), admin.getEmail(), admin.getRole());
	}

	private boolean isValidToken(String suppliedToken) {
		if (configuredToken.isBlank() || suppliedToken == null || suppliedToken.isBlank()) {
			return false;
		}
		return MessageDigest.isEqual(
				configuredToken.getBytes(StandardCharsets.UTF_8),
				suppliedToken.getBytes(StandardCharsets.UTF_8));
	}
}

package com.project.vdu.auth.service;

import com.project.vdu.security.JwtProperties;
import com.project.vdu.security.service.JwtService;
import com.project.vdu.auth.dto.CurrentUserResponse;
import com.project.vdu.auth.dto.LoginResponse;
import com.project.vdu.user.User;
import com.project.vdu.user.UserRepository;
import com.project.vdu.user.UserRole;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;

@Service
public class AuthService {

	private final AuthenticationManager authenticationManager;
	private final UserRepository userRepository;
	private final JwtService jwtService;
	private final JwtProperties jwtProperties;
	private final PasswordEncoder passwordEncoder;

	public AuthService(
			AuthenticationManager authenticationManager,
			UserRepository userRepository,
			JwtService jwtService,
			JwtProperties jwtProperties,
			PasswordEncoder passwordEncoder) {
		this.authenticationManager = authenticationManager;
		this.userRepository = userRepository;
		this.jwtService = jwtService;
		this.jwtProperties = jwtProperties;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional
	public LoginResponse register(String email, String password) {
		User user = new User(email, passwordEncoder.encode(password), UserRole.USER);
		String normalizedEmail = user.getEmail();
		if (userRepository.existsByEmail(normalizedEmail)) {
			throw new EmailAlreadyRegisteredException();
		}

		try {
			userRepository.saveAndFlush(user);
		} catch (DataIntegrityViolationException exception) {
			if (isUniqueConstraintViolation(exception)) {
				throw new EmailAlreadyRegisteredException();
			}
			throw exception;
		}

		authenticationManager.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(normalizedEmail, password));
		return createLoginResponse(user);
	}

	public LoginResponse login(String email, String password) {
		var authentication = authenticationManager.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(email, password));
		User user = userRepository.findByEmail(authentication.getName())
				.orElseThrow(() -> new IllegalStateException("Authenticated user was not found"));

		return createLoginResponse(user);
	}

	public CurrentUserResponse getCurrentUser(String subject) {
		if (subject == null || subject.isBlank()) {
			throw new BadCredentialsException("Invalid authentication");
		}
		long userId;
		try {
			userId = Long.parseLong(subject);
		}
		catch (NumberFormatException exception) {
			throw new BadCredentialsException("Invalid authentication");
		}

		User user = userRepository.findById(userId)
				.orElseThrow(() -> new BadCredentialsException("Invalid authentication"));
		return new CurrentUserResponse(user.getId(), user.getEmail(), user.getRole());
	}

	private LoginResponse createLoginResponse(User user) {
		return new LoginResponse(jwtService.generateToken(user), "Bearer", jwtProperties.getExpiration().toSeconds());
	}

	private static boolean isUniqueConstraintViolation(Throwable exception) {
		for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
			if (cause instanceof SQLException sqlException && "23505".equals(sqlException.getSQLState())) {
				return true;
			}
		}
		return false;
	}
}

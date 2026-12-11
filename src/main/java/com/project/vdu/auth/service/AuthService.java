package com.project.vdu.auth.service;

import com.project.vdu.auth.dto.CurrentUserResponse;
import com.project.vdu.auth.dto.LoginResponse;
import com.project.vdu.security.JwtProperties;
import com.project.vdu.security.service.JwtService;
import com.project.vdu.user.User;
import com.project.vdu.user.UserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

	private final AuthenticationManager authenticationManager;
	private final UserRepository userRepository;
	private final JwtService jwtService;
	private final JwtProperties jwtProperties;

	public AuthService(
			AuthenticationManager authenticationManager,
			UserRepository userRepository,
			JwtService jwtService,
			JwtProperties jwtProperties) {
		this.authenticationManager = authenticationManager;
		this.userRepository = userRepository;
		this.jwtService = jwtService;
		this.jwtProperties = jwtProperties;
	}

	public LoginResponse login(String email, String password) {
		var authentication = authenticationManager.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(email, password));
		User user = userRepository.findByEmail(authentication.getName())
				.orElseThrow(() -> new IllegalStateException("Authenticated user was not found"));

		return new LoginResponse(jwtService.generateToken(user), "Bearer", jwtProperties.getExpiration().toSeconds());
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
}

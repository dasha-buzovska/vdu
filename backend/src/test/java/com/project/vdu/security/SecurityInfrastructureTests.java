package com.project.vdu.security;

import com.project.vdu.security.service.CustomUserDetailsService;
import com.project.vdu.security.service.JwtService;
import com.project.vdu.user.User;
import com.project.vdu.user.UserRepository;
import com.project.vdu.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:security-tests;DB_CLOSE_DELAY=-1",
		"spring.flyway.placeholders.bird-name-pattern-ops=",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"app.security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"app.security.jwt.expiration=PT1H"
})
@AutoConfigureMockMvc
class SecurityInfrastructureTests {

	@Autowired
	private CustomUserDetailsService userDetailsService;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private AuthenticationManager authenticationManager;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private JwtDecoder jwtDecoder;

	@Autowired
	private JwtEncoder jwtEncoder;

	@Autowired
	private JwtAuthenticationConverter jwtAuthenticationConverter;

	@Autowired
	private MockMvc mockMvc;

	@Test
	void loadsExistingUserByNormalizedEmailAndMapsRole() {
		userRepository.saveAndFlush(new User(" Member@Example.com ", "encoded-password", UserRole.ADMIN));
		userRepository.saveAndFlush(new User("regular@example.com", "another-hash", UserRole.USER));

		UserDetails userDetails = userDetailsService.loadUserByUsername(" MEMBER@example.COM ");
		UserDetails regularUser = userDetailsService.loadUserByUsername("regular@example.com");

		assertThat(userDetails.getUsername()).isEqualTo("member@example.com");
		assertThat(userDetails.getPassword()).isEqualTo("encoded-password");
		assertThat(userDetails.getAuthorities())
				.extracting("authority")
				.containsExactly("ROLE_ADMIN");
		assertThat(regularUser.getAuthorities())
				.extracting("authority")
				.containsExactly("ROLE_USER");
	}

	@Test
	void unknownEmailThrowsSpringSecurityUsernameNotFoundException() {
		assertThatThrownBy(() -> userDetailsService.loadUserByUsername("missing@example.com"))
				.isInstanceOf(UsernameNotFoundException.class);
	}

	@Test
	void bcryptEncoderVerifiesEncodedPasswords() {
		String encodedPassword = passwordEncoder.encode("valid-password");

		assertThat(encodedPassword).startsWith("$2");
		assertThat(passwordEncoder.matches("valid-password", encodedPassword)).isTrue();
		assertThat(passwordEncoder.matches("wrong-password", encodedPassword)).isFalse();
	}

	@Test
	void authenticationManagerUsesDatabaseUserAndPasswordEncoder() {
		userRepository.saveAndFlush(new User(
				"auth@example.com", passwordEncoder.encode("valid-password"), UserRole.USER));

		assertThat(authenticationManager.authenticate(
						UsernamePasswordAuthenticationToken.unauthenticated(
								" AUTH@example.com ", "valid-password"))
				.isAuthenticated()).isTrue();
	}

	@Test
	void generatedTokenContainsSubjectRoleAndUtcTimestamps() {
		User user = userRepository.saveAndFlush(new User(
				"jwt@example.com", "password-hash", UserRole.ADMIN));
		Instant beforeGeneration = Instant.now();

		Jwt jwt = jwtDecoder.decode(jwtService.generateToken(user));

		assertThat(jwt.getSubject()).isEqualTo(user.getId().toString());
		assertThat(jwt.getClaimAsString("role")).isEqualTo("ADMIN");
		assertThat(jwt.getIssuedAt()).isNotNull().isBetween(beforeGeneration.minusSeconds(1), Instant.now());
		assertThat(jwt.getExpiresAt()).isEqualTo(jwt.getIssuedAt().plusSeconds(3600));
		assertThat(jwt.getClaims()).doesNotContainKeys("password", "passwordHash", "secret");
	}

	@Test
	void jwtDecoderRejectsExpiredToken() {
		Instant issuedAt = Instant.now().minusSeconds(7200);
		String token = jwtEncoder.encode(JwtEncoderParameters.from(
				org.springframework.security.oauth2.jwt.JwsHeader.with(MacAlgorithm.HS256).build(),
				JwtClaimsSet.builder()
						.subject("1")
						.claim("role", "USER")
						.issuedAt(issuedAt)
						.expiresAt(issuedAt.plusSeconds(60))
						.build())).getTokenValue();

		assertThatThrownBy(() -> jwtDecoder.decode(token)).isInstanceOf(JwtException.class);
	}

	@Test
	void jwtDecoderRejectsAlteredSignature() {
		User user = userRepository.saveAndFlush(new User(
				"signature@example.com", "password-hash", UserRole.USER));
		String[] tokenParts = jwtService.generateToken(user).split("\\.");
		char firstCharacter = tokenParts[2].charAt(0);
		tokenParts[2] = (firstCharacter == 'A' ? "B" : "A") + tokenParts[2].substring(1);
		String alteredToken = String.join(".", tokenParts);

		assertThatThrownBy(() -> jwtDecoder.decode(alteredToken)).isInstanceOf(JwtException.class);
	}

	@Test
	void jwtRoleClaimMapsToSpringSecurityAuthority() {
		User user = userRepository.saveAndFlush(new User(
				"authority@example.com", "password-hash", UserRole.USER));
		Jwt jwt = jwtDecoder.decode(jwtService.generateToken(user));

		assertThat(jwtAuthenticationConverter.convert(jwt).getAuthorities())
				.extracting("authority")
				.contains("ROLE_USER")
				.doesNotContain("SCOPE_read");
	}

	@Test
	void jwtPropertiesRequireValidBase64SecretOfAtLeast32Bytes() {
		JwtProperties missingSecret = new JwtProperties();
		assertThatThrownBy(missingSecret::validate)
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("JWT secret is required");

		JwtProperties invalidSecret = new JwtProperties();
		invalidSecret.setSecret("not a valid base64 value");
		assertThatThrownBy(invalidSecret::validate)
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("valid Base64")
				.hasMessageNotContaining("not a valid base64 value");

		JwtProperties shortSecret = new JwtProperties();
		shortSecret.setSecret("c2hvcnQ=");
		assertThatThrownBy(shortSecret::validate)
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("at least 32 bytes");
	}

	@Test
	void postLoginIsPublic() throws Exception {
		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void validBearerTokenAuthenticatesProtectedRequest() throws Exception {
		User user = userRepository.saveAndFlush(new User(
				"bearer@example.com", "password-hash", UserRole.USER));
		String token = jwtService.generateToken(user);

		mockMvc.perform(get("/api/auth/me")
						.header("Authorization", "Bearer " + token)
						.header("Origin", "http://localhost:5173"))
				.andExpect(status().isOk())
				.andExpect(result -> assertThat(result.getResponse()
						.getHeader("Access-Control-Allow-Origin")).isEqualTo("http://localhost:5173"));
	}

	@Test
	void preflightAllowsConfiguredOriginMethodsAndRequestHeaders() throws Exception {
		mockMvc.perform(options("/api/auth/me")
						.header("Origin", "http://localhost:5173")
						.header("Access-Control-Request-Method", "GET")
						.header("Access-Control-Request-Headers", "Authorization,Content-Type,Accept"))
				.andExpect(status().isOk())
				.andExpect(result -> {
					assertThat(result.getResponse().getHeader("Access-Control-Allow-Origin"))
							.isEqualTo("http://localhost:5173");
					assertThat(result.getResponse().getHeader("Access-Control-Allow-Methods"))
							.contains("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS");
					assertThat(result.getResponse().getHeader("Access-Control-Allow-Headers"))
							.containsIgnoringCase("Authorization")
							.containsIgnoringCase("Content-Type")
							.containsIgnoringCase("Accept");
				});
	}

	@Test
	void preflightDoesNotAllowUnconfiguredOrigin() throws Exception {
		mockMvc.perform(options("/api/auth/me")
						.header("Origin", "http://untrusted.example")
						.header("Access-Control-Request-Method", "GET")
						.header("Access-Control-Request-Headers", "Authorization"))
				.andExpect(status().isForbidden())
				.andExpect(result -> assertThat(result.getResponse()
						.getHeader("Access-Control-Allow-Origin")).isNull());
	}

	@Test
	void protectedEndpointsRejectUnauthenticatedRequests() throws Exception {
		mockMvc.perform(get("/api/auth/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(result -> assertThat(result.getRequest().getSession(false)).isNull());
		mockMvc.perform(get("/api/private"))
				.andExpect(status().isUnauthorized());
	}
}

package com.project.vdu.auth.controller;

import com.project.vdu.auth.dto.CurrentUserResponse;
import com.project.vdu.auth.dto.LoginResponse;
import com.project.vdu.auth.service.AdminBootstrapService;
import com.project.vdu.auth.service.InvalidBootstrapTokenException;
import com.project.vdu.security.JwtProperties;
import com.project.vdu.user.User;
import com.project.vdu.user.UserRepository;
import com.project.vdu.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:auth-login-tests;DB_CLOSE_DELAY=-1",
		"spring.flyway.placeholders.bird-name-pattern-ops=",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"app.security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"app.security.jwt.expiration=PT1H",
		"ADMIN_BOOTSTRAP_TOKEN=test-only-bootstrap-token"
})
@AutoConfigureMockMvc
class AuthControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtDecoder jwtDecoder;

	@Autowired
	private JwtEncoder jwtEncoder;

	@Autowired
	private JwtProperties jwtProperties;

	@Autowired
	private ObjectMapper objectMapper;

	@BeforeEach
	void clearUsers() {
		userRepository.deleteAllInBatch();
	}

	@Test
	void validCredentialsReturnJwtAndExpiration() throws Exception {
		User user = createUser("login-success@example.com", " correct-password ", UserRole.ADMIN);

		MvcResult result = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"LOGIN-SUCCESS@example.com","password":" correct-password "}
								"""))
				.andExpect(status().isOk())
				.andReturn();

		LoginResponse response = objectMapper.readValue(
				result.getResponse().getContentAsString(), LoginResponse.class);
		assertThat(response.accessToken()).isNotBlank();
		assertThat(response.tokenType()).isEqualTo("Bearer");
		assertThat(response.expiresIn()).isEqualTo(jwtProperties.getExpiration().toSeconds());

		Jwt jwt = jwtDecoder.decode(response.accessToken());
		assertThat(jwt.getSubject()).isEqualTo(user.getId().toString());
		assertThat(jwt.getClaimAsString("role")).isEqualTo("ADMIN");
		assertThat(jwt.getExpiresAt()).isEqualTo(jwt.getIssuedAt().plusSeconds(response.expiresIn()));
		assertThat(result.getResponse().getContentAsString())
				.doesNotContain("correct-password", "passwordHash", "secret");
	}

	@Test
	void unknownEmailAndIncorrectPasswordReturnGenericUnauthorizedResponse() throws Exception {
		createUser("login-failure@example.com", "correct-password", UserRole.USER);

		String unknownEmailResponse = assertGenericUnauthorized("""
				{"email":"unknown@example.com","password":"attempted-password"}
				""");
		String wrongPasswordResponse = assertGenericUnauthorized("""
				{"email":"login-failure@example.com","password":"wrong-password"}
				""");
		assertThat(unknownEmailResponse).isEqualTo(wrongPasswordResponse);
	}

	@Test
	void malformedOrMissingLoginFieldsReturnBadRequest() throws Exception {
		assertBadRequest("""
				{"email":"not-an-email","password":"password"}
				""");
		assertBadRequest("""
				{"email":"","password":"password"}
				""");
		assertBadRequest("""
				{"email":"missing-password@example.com"}
				""");
		assertBadRequest("""
				{"password":"password"}
				""");
	}

	@Test
	void publicRegistrationCreatesUserAndReturnsAuthenticatedJwt() throws Exception {
		String rawPassword = "SecurePassword123";
		MvcResult result = mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"New.User@Example.com","password":"SecurePassword123","role":"ADMIN"}
								"""))
				.andExpect(status().isCreated())
				.andReturn();

		String body = result.getResponse().getContentAsString();
		LoginResponse response = objectMapper.readValue(body, LoginResponse.class);
		assertThat(response.accessToken()).isNotBlank();
		assertThat(response.tokenType()).isEqualTo("Bearer");
		assertThat(response.expiresIn()).isEqualTo(jwtProperties.getExpiration().toSeconds());
		assertThat(objectMapper.readTree(body).propertyNames())
				.containsExactlyInAnyOrder("accessToken", "tokenType", "expiresIn");
		assertThat(body).doesNotContain(rawPassword, "passwordHash", "secret", "new.user@example.com");

		User user = userRepository.findByEmail("new.user@example.com").orElseThrow();
		assertThat(user.getRole()).isEqualTo(UserRole.USER);
		assertThat(user.getPasswordHash()).isNotEqualTo(rawPassword);
		assertThat(passwordEncoder.matches(rawPassword, user.getPasswordHash())).isTrue();

		Jwt jwt = jwtDecoder.decode(response.accessToken());
		assertThat(jwt.getSubject()).isEqualTo(user.getId().toString());
		assertThat(jwt.getClaimAsString("role")).isEqualTo("USER");

		MvcResult currentUserResult = mockMvc.perform(get("/api/auth/me")
						.header("Authorization", "Bearer " + response.accessToken()))
				.andExpect(status().isOk())
				.andReturn();
		CurrentUserResponse currentUser = objectMapper.readValue(
				currentUserResult.getResponse().getContentAsString(), CurrentUserResponse.class);
		assertThat(currentUser.id()).isEqualTo(user.getId());
		assertThat(currentUser.email()).isEqualTo("new.user@example.com");
		assertThat(currentUser.role()).isEqualTo(UserRole.USER);
	}

	@Test
	void registrationRejectsDuplicateEmailIncludingDifferentCase() throws Exception {
		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"duplicate@example.com","password":"SecurePassword123"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"DUPLICATE@EXAMPLE.COM","password":"AnotherPassword123"}
								"""))
				.andExpect(status().isConflict())
				.andExpect(result -> assertThat(result.getResponse().getContentAsString())
						.contains("Email is already registered")
						.doesNotContain("AnotherPassword123", "passwordHash"));
		assertThat(userRepository.count()).isEqualTo(1);
	}

	@Test
	void registrationRejectsInvalidOrMissingEmailAndPassword() throws Exception {
		assertRegistrationBadRequest("""
				{"email":"invalid-email","password":"SecurePassword123"}
				""");
		assertRegistrationBadRequest("""
				{"email":"missing-password@example.com"}
				""");
		assertRegistrationBadRequest("""
				{"password":"SecurePassword123"}
				""");
		assertRegistrationBadRequest("""
				{"email":"short-password@example.com","password":"short"}
				""");
		assertRegistrationBadRequest("""
				{"email":"blank-password@example.com","password":" "}
				""");
		assertThat(userRepository.count()).isZero();
	}

	@Test
	void currentUserReturnsPersistedDetailsForJwtSubjectAndIgnoresClientId() throws Exception {
		User user = createUser("current-user@example.com", "password", UserRole.USER);
		String token = tokenFor(user.getId().toString(), "ADMIN", Instant.now().plusSeconds(3600));

		MvcResult result = mockMvc.perform(get("/api/auth/me")
						.queryParam("id", "999999")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andReturn();
		CurrentUserResponse response = objectMapper.readValue(
				result.getResponse().getContentAsString(), CurrentUserResponse.class);
		assertThat(response.id()).isEqualTo(user.getId());
		assertThat(response.email()).isEqualTo("current-user@example.com");
		assertThat(response.role()).isEqualTo(UserRole.USER);
		assertThat(result.getResponse().getContentAsString())
				.doesNotContain("password", "passwordHash", "secret", "accessToken");
	}

	@Test
	void currentUserRejectsRequestsWithoutValidBearerToken() throws Exception {
		mockMvc.perform(get("/api/auth/me"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer invalid.token.value"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/auth/me")
						.header("Authorization", "Bearer " + tokenFor(
								"1", "USER", Instant.now().minusSeconds(1))))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void currentUserRejectsJwtSubjectWithoutPersistedUser() throws Exception {
		mockMvc.perform(get("/api/auth/me")
						.header("Authorization", "Bearer " + tokenFor(
								"999999", "USER", Instant.now().plusSeconds(3600))))
				.andExpect(status().isUnauthorized())
				.andExpect(result -> assertThat(result.getResponse().getContentAsString())
						.doesNotContain("999999", "BadCredentialsException"));
	}

	@Test
	void bootstrapCreatesAdminWithBcryptAndSafeResponseAndAdminCanLogin() throws Exception {
		String rawPassword = "bootstrap-password";
		MvcResult result = mockMvc.perform(post("/api/auth/bootstrap-admin")
						.header("X-Admin-Bootstrap-Token", "test-only-bootstrap-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"INITIAL-ADMIN@example.com","password":"bootstrap-password"}
								"""))
				.andExpect(status().isCreated())
				.andReturn();

		String body = result.getResponse().getContentAsString();
		var response = objectMapper.readTree(body);
		assertThat(response.propertyNames()).containsExactlyInAnyOrder("id", "email", "role");
		assertThat(response.get("email").asString()).isEqualTo("initial-admin@example.com");
		assertThat(response.get("role").asString()).isEqualTo("ADMIN");
		assertThat(body).doesNotContain(rawPassword, "passwordHash", "test-only-bootstrap-token");

		User admin = userRepository.findByEmail("initial-admin@example.com").orElseThrow();
		assertThat(admin.getRole()).isEqualTo(UserRole.ADMIN);
		assertThat(admin.getPasswordHash()).isNotEqualTo(rawPassword);
		assertThat(passwordEncoder.matches(rawPassword, admin.getPasswordHash())).isTrue();

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"initial-admin@example.com","password":"bootstrap-password"}
								"""))
				.andExpect(status().isOk());
	}

	@Test
	void bootstrapRequiresConfiguredTokenAndRejectsRepeatOrExistingAdmin() throws Exception {
		String request = """
				{"email":"initial-admin@example.com","password":"bootstrap-password"}
				""";

		mockMvc.perform(post("/api/auth/bootstrap-admin")
						.contentType(MediaType.APPLICATION_JSON)
						.content(request))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/auth/bootstrap-admin")
						.header("X-Admin-Bootstrap-Token", "wrong-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content(request))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(post("/api/auth/bootstrap-admin")
						.header("X-Admin-Bootstrap-Token", "test-only-bootstrap-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content(request))
				.andExpect(status().isCreated());
		mockMvc.perform(post("/api/auth/bootstrap-admin")
						.header("X-Admin-Bootstrap-Token", "test-only-bootstrap-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"another-admin@example.com","password":"another-password"}
								"""))
				.andExpect(status().isConflict());
		assertThat(userRepository.count()).isEqualTo(1);
	}

	@Test
	void bootstrapIsDisabledWhenTokenIsNotConfigured() {
		AdminBootstrapService disabledService = new AdminBootstrapService(
				userRepository, passwordEncoder, "");

		assertThatThrownBy(() -> disabledService.createAdmin(
				"test-only-bootstrap-token", "disabled@example.com", "bootstrap-password"))
				.isInstanceOf(InvalidBootstrapTokenException.class);
		assertThat(userRepository.count()).isZero();
	}

	@Test
	void existingAdminPreventsBootstrap() throws Exception {
		createUser("already-admin@example.com", "existing-password", UserRole.ADMIN);

		mockMvc.perform(post("/api/auth/bootstrap-admin")
						.header("X-Admin-Bootstrap-Token", "test-only-bootstrap-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"another-admin@example.com","password":"another-password"}
								"""))
				.andExpect(status().isConflict());
		assertThat(userRepository.count()).isEqualTo(1);
	}

	@Test
	void invalidBootstrapRequestReturnsBadRequest() throws Exception {
		mockMvc.perform(post("/api/auth/bootstrap-admin")
						.header("X-Admin-Bootstrap-Token", "test-only-bootstrap-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"invalid-email","password":"short"}
								"""))
				.andExpect(status().isBadRequest());
		mockMvc.perform(post("/api/auth/bootstrap-admin")
						.header("X-Admin-Bootstrap-Token", "test-only-bootstrap-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"admin@example.com"}
								"""))
				.andExpect(status().isBadRequest());
		assertThat(userRepository.count()).isZero();
	}

	private User createUser(String email, String password, UserRole role) {
		return userRepository.saveAndFlush(new User(email, passwordEncoder.encode(password), role));
	}

	private String tokenFor(String subject, String role, Instant expiresAt) {
		Instant issuedAt = expiresAt.isBefore(Instant.now())
				? expiresAt.minusSeconds(3600)
				: Instant.now().minusSeconds(1);
		return jwtEncoder.encode(JwtEncoderParameters.from(
				org.springframework.security.oauth2.jwt.JwsHeader.with(MacAlgorithm.HS256).build(),
				JwtClaimsSet.builder()
						.subject(subject)
						.claim("role", role)
						.issuedAt(issuedAt)
						.expiresAt(expiresAt)
						.build())).getTokenValue();
	}

	private String assertGenericUnauthorized(String requestBody) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(requestBody))
				.andExpect(status().isUnauthorized())
				.andReturn();

		assertThat(result.getResponse().getContentAsString())
				.contains("Invalid email or password")
				.doesNotContain("attempted-password", "wrong-password", "UsernameNotFoundException");
		return result.getResponse().getContentAsString();
	}

	private void assertBadRequest(String requestBody) throws Exception {
		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(requestBody))
				.andExpect(status().isBadRequest());
	}

	private void assertRegistrationBadRequest(String requestBody) throws Exception {
		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(requestBody))
				.andExpect(status().isBadRequest());
	}
}

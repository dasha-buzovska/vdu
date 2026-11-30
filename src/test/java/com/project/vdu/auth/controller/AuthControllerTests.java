package com.project.vdu.auth.controller;

import com.project.vdu.auth.dto.LoginResponse;
import com.project.vdu.security.JwtProperties;
import com.project.vdu.user.User;
import com.project.vdu.user.UserRepository;
import com.project.vdu.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:auth-login-tests;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"app.security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"app.security.jwt.expiration=PT1H"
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
	private JwtProperties jwtProperties;

	@Autowired
	private ObjectMapper objectMapper;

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

	private User createUser(String email, String password, UserRole role) {
		return userRepository.saveAndFlush(new User(email, passwordEncoder.encode(password), role));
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
}

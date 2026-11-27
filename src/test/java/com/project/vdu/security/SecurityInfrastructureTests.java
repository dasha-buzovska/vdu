package com.project.vdu.security;

import com.project.vdu.security.service.CustomUserDetailsService;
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
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:security-tests;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.datasource.driver-class-name=org.h2.Driver"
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
	void postLoginIsPublic() throws Exception {
		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isNotFound());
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

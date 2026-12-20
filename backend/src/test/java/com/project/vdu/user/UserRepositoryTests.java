package com.project.vdu.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = {
		"spring.jpa.hibernate.ddl-auto=validate",
		"spring.flyway.placeholders.bird-name-pattern-ops="
})
class UserRepositoryTests {

	@Autowired
	private UserRepository userRepository;

	@Test
	void savesUserWithNormalizedEmailAndFindsItByEmail() {
		User saved = userRepository.saveAndFlush(
				new User("  USER@Example.COM  ", "hashed-value", UserRole.USER));

		assertThat(saved.getEmail()).isEqualTo("user@example.com");
		assertThat(saved.getCreatedAt()).isNotNull();
		assertThat(userRepository.findByEmail("user@example.com")).contains(saved);
		assertThat(userRepository.existsByEmail("user@example.com")).isTrue();
	}

	@Test
	void databaseEnforcesUniqueEmail() {
		userRepository.saveAndFlush(new User("user@example.com", "first-hash", UserRole.USER));

		assertThatThrownBy(() -> userRepository.saveAndFlush(
				new User(" USER@EXAMPLE.COM ", "second-hash", UserRole.ADMIN)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void databaseRejectsMissingRequiredFields() {
		assertThatThrownBy(() -> userRepository.saveAndFlush(
				new User("user@example.com", null, null)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void passwordHashIsNotSerialized() {
		String json = new ObjectMapper().writeValueAsString(
				new User("user@example.com", "hashed-value", UserRole.USER));

		assertThat(json).doesNotContain("passwordHash", "hashed-value");
	}
}

package com.project.vdu.bird.controller;

import com.project.vdu.bird.Bird;
import com.project.vdu.bird.BirdRepository;
import com.project.vdu.bird.dto.BirdResponse;
import com.project.vdu.security.service.JwtService;
import com.project.vdu.user.User;
import com.project.vdu.user.UserRepository;
import com.project.vdu.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.text.Collator;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:bird-api-tests;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.flyway.placeholders.bird-name-pattern-ops=",
		"app.security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"app.security.jwt.expiration=PT1H"
})
@AutoConfigureMockMvc
class BirdControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private BirdRepository birdRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void authenticatedUsersCanReadAllSeededBirdsInUkrainianAlphabeticalOrder() throws Exception {
		User user = createUser(UserRole.USER);
		User admin = createUser(UserRole.ADMIN);

		mockMvc.perform(get("/api/birds"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/birds")
						.header("Authorization", bearerToken(admin)))
				.andExpect(status().isOk());

		MvcResult result = mockMvc.perform(get("/api/birds")
						.header("Authorization", bearerToken(user)))
				.andExpect(status().isOk())
				.andReturn();

		BirdResponse[] birds = objectMapper.readValue(
				result.getResponse().getContentAsString(), BirdResponse[].class);
		List<String> names = Arrays.stream(birds).map(BirdResponse::nameUk).toList();
		Collator collator = Collator.getInstance(Locale.forLanguageTag("uk"));

		assertThat(Arrays.stream(birds))
				.anySatisfy(bird -> {
					assertThat(bird.nameUk()).isEqualTo("Орябок лісовий");
					assertThat(bird.nameLatin()).isEqualTo("Tetrastes bonasia; Bonasa bonasia");
				});
		assertThat(names).isSortedAccordingTo(collator);
	}

	@Test
	void searchFindsUkrainianPrefixesCaseInsensitivelyAndBlankSearchReturnsAllBirds() throws Exception {
		User user = createUser(UserRole.USER);
		String token = bearerToken(user);

		MvcResult lowerCaseSearch = mockMvc.perform(get("/api/birds")
						.param("search", "оря")
						.header("Authorization", token))
				.andExpect(status().isOk())
				.andReturn();
		BirdResponse[] lowerCaseBirds = objectMapper.readValue(
				lowerCaseSearch.getResponse().getContentAsString(), BirdResponse[].class);
		assertThat(lowerCaseBirds).extracting(BirdResponse::nameUk).containsExactly("Орябок лісовий");

		MvcResult upperCaseSearch = mockMvc.perform(get("/api/birds")
						.param("search", "ОРЯ")
						.header("Authorization", token))
				.andExpect(status().isOk())
				.andReturn();
		assertThat(objectMapper.readValue(
				upperCaseSearch.getResponse().getContentAsString(), BirdResponse[].class))
				.extracting(BirdResponse::nameUk)
				.containsExactly("Орябок лісовий");

		MvcResult wildcardSearch = mockMvc.perform(get("/api/birds")
						.param("search", "%")
						.header("Authorization", token))
				.andExpect(status().isOk())
				.andReturn();
		assertThat(objectMapper.readValue(
				wildcardSearch.getResponse().getContentAsString(), BirdResponse[].class)).isEmpty();

		MvcResult emptySearch = mockMvc.perform(get("/api/birds")
						.param("search", "   ")
						.header("Authorization", token))
				.andExpect(status().isOk())
				.andReturn();
		BirdResponse[] allBirds = objectMapper.readValue(
				emptySearch.getResponse().getContentAsString(), BirdResponse[].class);
		assertThat(allBirds).hasSize(429);
	}

	@Test
	void adminCanCreateUpdateAndDeleteBird() throws Exception {
		User admin = createUser(UserRole.ADMIN);
		String token = bearerToken(admin);
		String suffix = UUID.randomUUID().toString();
		String createBody = """
				{"nameUk":"  Тестовий птах %s  ","nameLatin":"  Testus avis %s  "}
				""".formatted(suffix, suffix);

		MvcResult createdResult = mockMvc.perform(post("/api/birds")
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(createBody))
				.andExpect(status().isCreated())
				.andReturn();
		BirdResponse created = objectMapper.readValue(
				createdResult.getResponse().getContentAsString(), BirdResponse.class);
		assertThat(created.nameUk()).isEqualTo("Тестовий птах " + suffix);
		assertThat(created.nameLatin()).isEqualTo("Testus avis " + suffix);

		mockMvc.perform(put("/api/birds/{id}", created.id())
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nameUk":"Тестовий птах %s","nameLatin":"Testus avis %s"}
								""".formatted(suffix, suffix)))
				.andExpect(status().isOk());

		mockMvc.perform(put("/api/birds/{id}", created.id())
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nameUk":"Оновлений птах %s","nameLatin":"Avis testus %s"}
								""".formatted(suffix, suffix)))
				.andExpect(status().isOk());

		mockMvc.perform(delete("/api/birds/{id}", created.id())
						.header("Authorization", token))
				.andExpect(status().isNoContent());
		assertThat(birdRepository.existsById(created.id())).isFalse();
	}

	@Test
	void onlyAdminsCanCreateUpdateOrDeleteBirds() throws Exception {
		User user = createUser(UserRole.USER);
		Bird bird = birdRepository.saveAndFlush(new Bird(
				"Захищений птах " + UUID.randomUUID(),
				"Protectus avis " + UUID.randomUUID()));
		String token = bearerToken(user);
		String body = """
				{"nameUk":"Заборонений птах","nameLatin":"Forbiddenus avis"}
				""";

		mockMvc.perform(post("/api/birds")
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isForbidden());
		mockMvc.perform(put("/api/birds/{id}", bird.getId())
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isForbidden());
		mockMvc.perform(delete("/api/birds/{id}", bird.getId())
						.header("Authorization", token))
				.andExpect(status().isForbidden());
	}

	@Test
	void duplicateNamesAreRejectedCaseInsensitivelyAndByDatabaseConstraint() throws Exception {
		User admin = createUser(UserRole.ADMIN);
		String token = bearerToken(admin);
		String suffix = UUID.randomUUID().toString();
		String latinName = "Duplicateus avis " + suffix;
		Bird existing = birdRepository.saveAndFlush(new Bird(
				"Оригінальний птах " + suffix,
				latinName));

		mockMvc.perform(post("/api/birds")
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nameUk":"Інша назва %s","nameLatin":"%s"}
								""".formatted(suffix, latinName.toUpperCase(Locale.ROOT))))
				.andExpect(status().isConflict());
		mockMvc.perform(post("/api/birds")
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nameUk":"Оригінальний птах %s","nameLatin":"Uniqueus avis %s"}
								""".formatted(suffix, suffix)))
				.andExpect(status().isConflict());

		assertThatThrownBy(() -> birdRepository.saveAndFlush(new Bird(
				"Database duplicate " + suffix,
				latinName.toLowerCase(Locale.ROOT))))
				.isInstanceOf(DataIntegrityViolationException.class);
		assertThat(birdRepository.existsById(existing.getId())).isTrue();
	}

	@Test
	void missingBirdReturnsNotFoundAndReferencedBirdCannotBeDeleted() throws Exception {
		User admin = createUser(UserRole.ADMIN);
		String token = bearerToken(admin);

		mockMvc.perform(put("/api/birds/{id}", Long.MAX_VALUE)
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nameUk":"Відсутній","nameLatin":"Missingus avis"}
								"""))
				.andExpect(status().isNotFound());
		mockMvc.perform(delete("/api/birds/{id}", Long.MAX_VALUE)
						.header("Authorization", token))
				.andExpect(status().isNotFound());

	}

	@Test
	void blankNamesAreRejected() throws Exception {
		User admin = createUser(UserRole.ADMIN);

		mockMvc.perform(post("/api/birds")
						.header("Authorization", bearerToken(admin))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nameUk":"  ","nameLatin":"Latin"}
								"""))
				.andExpect(status().isBadRequest());
	}

	private User createUser(UserRole role) {
		return userRepository.saveAndFlush(new User(
				role.name().toLowerCase() + "-" + UUID.randomUUID() + "@example.com",
				"password-hash",
				role));
	}

	private String bearerToken(User user) {
		return "Bearer " + jwtService.generateToken(user);
	}
}

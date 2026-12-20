package com.project.vdu.competition.controller;

import com.project.vdu.competition.Competition;
import com.project.vdu.competition.CompetitionRepository;
import com.project.vdu.competition.CompetitionStatus;
import com.project.vdu.competition.dto.CompetitionResponse;
import com.project.vdu.security.service.JwtService;
import com.project.vdu.user.User;
import com.project.vdu.user.UserRepository;
import com.project.vdu.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:competition-api-tests;DB_CLOSE_DELAY=-1",
		"spring.flyway.placeholders.bird-name-pattern-ops=",
		"spring.datasource.username=sa",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"app.security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"app.security.jwt.expiration=PT1H"
})
@AutoConfigureMockMvc
class CompetitionControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private CompetitionRepository competitionRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private ObjectMapper objectMapper;

	@BeforeEach
	void clearData() {
		competitionRepository.deleteAllInBatch();
		userRepository.deleteAllInBatch();
	}

	@Test
	void adminCreatesDraftCompetitionAndGetsLocationHeader() throws Exception {
		String token = createUser(UserRole.ADMIN);

		MvcResult result = mockMvc.perform(post("/api/competitions")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Spring Migration","startDate":"2027-04-10","endDate":"2027-04-12"}
								"""))
				.andExpect(status().isCreated())
				.andReturn();

		CompetitionResponse response = objectMapper.readValue(
				result.getResponse().getContentAsString(), CompetitionResponse.class);
		assertThat(response.id()).isNotNull();
		assertThat(response.name()).isEqualTo("Spring Migration");
		assertThat(response.startDate()).isEqualTo(LocalDate.of(2027, 4, 10));
		assertThat(response.endDate()).isEqualTo(LocalDate.of(2027, 4, 12));
		assertThat(response.status()).isEqualTo(CompetitionStatus.DRAFT);
		assertThat(competitionRepository.findById(response.id()).orElseThrow().getStatus())
				.isEqualTo(CompetitionStatus.DRAFT);
		assertThat(result.getResponse().getHeader("Location"))
				.endsWith("/api/competitions/" + response.id());
	}

	@Test
	void userCanRetrieveCompetitionsInDeterministicStartDateOrder() throws Exception {
		String token = createUser(UserRole.USER);
		mockMvc.perform(get("/api/competitions").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(result -> assertThat(result.getResponse().getContentAsString()).isEqualTo("[]"));

		Competition later = saveCompetition("Later", LocalDate.of(2027, 6, 1));
		Competition earlier = saveCompetition("Earlier", LocalDate.of(2027, 5, 1));
		Competition sameDate = saveCompetition("Same date", LocalDate.of(2027, 5, 1));

		MvcResult result = mockMvc.perform(get("/api/competitions")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andReturn();
		CompetitionResponse[] competitions = objectMapper.readValue(
				result.getResponse().getContentAsString(), CompetitionResponse[].class);

		assertThat(competitions).extracting(CompetitionResponse::name)
				.containsExactly("Earlier", "Same date", "Later");
		assertThat(competitions).extracting(CompetitionResponse::id)
				.containsExactly(earlier.getId(), sameDate.getId(), later.getId());

		mockMvc.perform(get("/api/competitions/{id}", earlier.getId())
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(resultFor -> assertThat(resultFor.getResponse().getContentAsString())
						.contains("\"name\":\"Earlier\"").doesNotContain("passwordHash"));
	}

	@Test
	void adminCanUpdateAndDeleteAndMissingCompetitionReturnsNotFound() throws Exception {
		String token = createUser(UserRole.ADMIN);
		Competition competition = saveCompetition("Draft", LocalDate.of(2027, 7, 1));

		MvcResult updatedResult = mockMvc.perform(put("/api/competitions/{id}", competition.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Published Event","startDate":"2027-08-01","endDate":"2027-08-05","status":"PUBLISHED"}
								"""))
				.andExpect(status().isOk())
				.andReturn();
		CompetitionResponse updated = objectMapper.readValue(
				updatedResult.getResponse().getContentAsString(), CompetitionResponse.class);
		assertThat(updated.name()).isEqualTo("Published Event");
		assertThat(updated.startDate()).isEqualTo(LocalDate.of(2027, 8, 1));
		assertThat(updated.endDate()).isEqualTo(LocalDate.of(2027, 8, 5));
		assertThat(updated.status()).isEqualTo(CompetitionStatus.PUBLISHED);
		assertThat(competitionRepository.findById(competition.getId()).orElseThrow().getStatus())
				.isEqualTo(CompetitionStatus.PUBLISHED);

		mockMvc.perform(put("/api/competitions/{id}", competition.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Published Event","startDate":"2027-08-01","endDate":"2027-08-05","status":"PUBLISHED"}
								"""))
				.andExpect(status().isConflict());

		mockMvc.perform(put("/api/competitions/{id}", competition.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Edited Published Event","startDate":"2027-08-01","endDate":"2027-08-05"}
								"""))
				.andExpect(status().isOk())
				.andExpect(result -> assertThat(result.getResponse().getContentAsString())
						.contains("\"status\":\"PUBLISHED\"", "\"name\":\"Edited Published Event\""));

		mockMvc.perform(put("/api/competitions/{id}", competition.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Unpublish Attempt","startDate":"2027-08-01","endDate":"2027-08-05","status":"DRAFT"}
								"""))
				.andExpect(status().isConflict());
		assertThat(competitionRepository.findById(competition.getId()).orElseThrow().getStatus())
				.isEqualTo(CompetitionStatus.PUBLISHED);

		mockMvc.perform(delete("/api/competitions/{id}", competition.getId())
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isNoContent());
		assertThat(competitionRepository.existsById(competition.getId())).isFalse();
		mockMvc.perform(get("/api/competitions/{id}", competition.getId())
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());
		mockMvc.perform(put("/api/competitions/{id}", competition.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Missing","startDate":"2027-08-01","endDate":"2027-08-05","status":"DRAFT"}
								"""))
				.andExpect(status().isNotFound());
		mockMvc.perform(delete("/api/competitions/{id}", competition.getId())
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	@Test
	void regularUserCannotCreateUpdateOrDeleteCompetitions() throws Exception {
		String token = createUser(UserRole.USER);
		Competition competition = saveCompetition("Existing", LocalDate.of(2027, 9, 1));

		mockMvc.perform(post("/api/competitions")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(createRequest("Forbidden")))
				.andExpect(status().isForbidden());
		mockMvc.perform(put("/api/competitions/{id}", competition.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Forbidden","startDate":"2027-09-01","endDate":"2027-09-02","status":"PUBLISHED"}
								"""))
				.andExpect(status().isForbidden());
		mockMvc.perform(delete("/api/competitions/{id}", competition.getId())
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void unauthenticatedCompetitionRequestsReturnUnauthorized() throws Exception {
		mockMvc.perform(get("/api/competitions")).andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/competitions")
						.contentType(MediaType.APPLICATION_JSON)
						.content(createRequest("Unauthorized")))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void invalidRequestsAndDateRangesReturnBadRequest() throws Exception {
		String token = createUser(UserRole.ADMIN);
		assertBadRequest(token, """
				{"name":" ","startDate":"2027-01-01","endDate":"2027-01-02"}
				""");
		assertBadRequest(token, """
				{"name":"Missing dates"}
				""");
		assertBadRequest(token, "{\"name\":\"" + "x".repeat(256)
				+ "\",\"startDate\":\"2027-01-01\",\"endDate\":\"2027-01-02\"}");
		assertBadRequest(token, """
				{"name":"Invalid range","startDate":"2027-01-03","endDate":"2027-01-02"}
				""");

		Competition competition = saveCompetition("To update", LocalDate.of(2027, 1, 1));
		mockMvc.perform(put("/api/competitions/{id}", competition.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Invalid status","startDate":"2027-01-01","endDate":"2027-01-02","status":"CANCELLED"}
								"""))
				.andExpect(status().isBadRequest());
	}

	@Test
	void databaseEnforcesCompetitionDateRange() {
		assertThatThrownBy(() -> competitionRepository.saveAndFlush(
				new Competition("Invalid range", LocalDate.of(2027, 2, 2), LocalDate.of(2027, 2, 1))))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	private String createUser(UserRole role) {
		User user = userRepository.saveAndFlush(new User(
				role.name().toLowerCase() + "@example.com",
				passwordEncoder.encode("test-password"),
				role));
		return jwtService.generateToken(user);
	}

	private Competition saveCompetition(String name, LocalDate startDate) {
		return competitionRepository.saveAndFlush(
				new Competition(name, startDate, startDate.plusDays(2)));
	}

	private String createRequest(String name) {
		return """
				{"name":"%s","startDate":"2027-04-10","endDate":"2027-04-12"}
				""".formatted(name);
	}

	private void assertBadRequest(String token, String requestBody) throws Exception {
		mockMvc.perform(post("/api/competitions")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(requestBody))
				.andExpect(status().isBadRequest());
	}
}

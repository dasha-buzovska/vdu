package com.project.vdu.team.controller;

import com.project.vdu.competition.Competition;
import com.project.vdu.competition.CompetitionRepository;
import com.project.vdu.team.Team;
import com.project.vdu.team.TeamCompetition;
import com.project.vdu.team.TeamCompetitionRepository;
import com.project.vdu.team.TeamMembershipRepository;
import com.project.vdu.team.TeamMembershipRole;
import com.project.vdu.team.TeamRepository;
import com.project.vdu.team.dto.TeamResponse;
import com.project.vdu.team.service.TeamService;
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
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:team-api-tests;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"app.security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"app.security.jwt.expiration=PT1H"
})
@AutoConfigureMockMvc
class TeamControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private TeamRepository teamRepository;

	@Autowired
	private TeamMembershipRepository teamMembershipRepository;

	@Autowired
	private CompetitionRepository competitionRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private TeamService teamService;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private ObjectMapper objectMapper;

	@MockitoSpyBean
	private TeamCompetitionRepository teamCompetitionRepository;

	@BeforeEach
	void clearData() {
		teamCompetitionRepository.deleteAllInBatch();
		teamMembershipRepository.deleteAllInBatch();
		teamRepository.deleteAllInBatch();
		competitionRepository.deleteAllInBatch();
		userRepository.deleteAllInBatch();
	}

	@Test
	void userCreatesTeamAndBecomesCaptainForSelectedCompetition() throws Exception {
		User user = createUser(UserRole.USER, "captain@example.com");
		Competition competition = createCompetition("Birding Day");

		MvcResult result = mockMvc.perform(post("/api/competitions/{competitionId}/teams", competition.getId())
						.header("Authorization", "Bearer " + jwtService.generateToken(user))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Соколи","captainId":999,"role":"ADMIN","competitionId":999}
								"""))
				.andExpect(status().isCreated())
				.andReturn();

		String body = result.getResponse().getContentAsString();
		TeamResponse response = objectMapper.readValue(body, TeamResponse.class);
		assertThat(response.id()).isNotNull();
		assertThat(response.name()).isEqualTo("Соколи");
		assertThat(response.createdAt()).isNotNull();
		assertThat(response.competitionId()).isEqualTo(competition.getId());
		assertThat(response.captainUserId()).isEqualTo(user.getId());
		assertThat(response.captainRole()).isEqualTo(TeamMembershipRole.CAPTAIN);
		assertThat(body).doesNotContain("password", "passwordHash", "captain@example.com");

		Team team = teamRepository.findById(response.id()).orElseThrow();
		LocalDateTime createdAt = team.getCreatedAt();
		assertThat(createdAt.getYear()).isEqualTo(response.createdAt().getYear());
		assertThat(createdAt.getMonthValue()).isEqualTo(response.createdAt().getMonthValue());
		assertThat(createdAt.getDayOfMonth()).isEqualTo(response.createdAt().getDayOfMonth());
		assertThat(createdAt.getHour()).isEqualTo(response.createdAt().getHour());
		assertThat(createdAt.getMinute()).isEqualTo(response.createdAt().getMinute());
		assertThat(createdAt.getSecond()).isEqualTo(response.createdAt().getSecond());
		assertThat(teamMembershipRepository.findAll())
				.singleElement()
				.satisfies(membership -> {
					assertThat(membership.getTeam().getId()).isEqualTo(team.getId());
					assertThat(membership.getUser().getId()).isEqualTo(user.getId());
					assertThat(membership.getRole()).isEqualTo(TeamMembershipRole.CAPTAIN);
				});
		assertThat(teamCompetitionRepository.findAll())
				.singleElement()
				.satisfies(participation -> {
					assertThat(participation.getTeam().getId()).isEqualTo(team.getId());
					assertThat(participation.getCompetition().getId()).isEqualTo(competition.getId());
				});
	}

	@Test
	void endpointRequiresUserRoleAndRejectsUnauthenticatedOrAdmin() throws Exception {
		Competition competition = createCompetition("Birding Day");
		User user = createUser(UserRole.USER, "member@example.com");
		User admin = createUser(UserRole.ADMIN, "admin@example.com");

		mockMvc.perform(post("/api/competitions/{competitionId}/teams", competition.getId())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"No token"}
								"""))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/competitions/{competitionId}/teams", competition.getId())
						.header("Authorization", "Bearer " + jwtService.generateToken(admin))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Admin team"}
								"""))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/competitions/{competitionId}/teams", competition.getId())
						.header("Authorization", "Bearer " + jwtService.generateToken(user))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"User team"}
								"""))
				.andExpect(status().isCreated());
	}

	@Test
	void blankNameIsRejectedAndMissingCompetitionReturnsNotFound() throws Exception {
		User user = createUser(UserRole.USER, "member@example.com");
		Competition competition = createCompetition("Birding Day");
		String token = jwtService.generateToken(user);

		mockMvc.perform(post("/api/competitions/{competitionId}/teams", competition.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"  "}
								"""))
				.andExpect(status().isBadRequest());
		mockMvc.perform(post("/api/competitions/{competitionId}/teams", 999999L)
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"No competition"}
								"""))
				.andExpect(status().isNotFound());

		assertThat(teamRepository.count()).isZero();
		assertThat(teamMembershipRepository.count()).isZero();
		assertThat(teamCompetitionRepository.count()).isZero();
	}

	@Test
	void teamCanParticipateInMultipleCompetitionsButNotTwiceInOne() {
		Team team = teamRepository.saveAndFlush(new Team("Migrating Birds"));
		Competition firstCompetition = createCompetition("Spring");
		Competition secondCompetition = createCompetition("Autumn");

		teamCompetitionRepository.saveAndFlush(new TeamCompetition(team, firstCompetition));
		teamCompetitionRepository.saveAndFlush(new TeamCompetition(team, secondCompetition));

		assertThat(teamCompetitionRepository.findAll())
				.extracting(participation -> participation.getCompetition().getId())
				.containsExactlyInAnyOrder(firstCompetition.getId(), secondCompetition.getId());
		assertThatThrownBy(() -> teamCompetitionRepository.saveAndFlush(
				new TeamCompetition(team, firstCompetition)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void failureCreatingParticipationRollsBackTeamAndCaptainMembership() {
		User user = createUser(UserRole.USER, "captain@example.com");
		Competition competition = createCompetition("Birding Day");
		doThrow(new IllegalStateException("simulated participation persistence failure"))
				.when(teamCompetitionRepository)
				.saveAndFlush(any(TeamCompetition.class));

		assertThatThrownBy(() -> teamService.create(competition.getId(), "Atomic Team", user.getId().toString()))
				.isInstanceOf(InvalidDataAccessApiUsageException.class);

		assertThat(teamRepository.count()).isZero();
		assertThat(teamMembershipRepository.count()).isZero();
		assertThat(teamCompetitionRepository.count()).isZero();
	}

	private User createUser(UserRole role, String email) {
		return userRepository.saveAndFlush(
				new User(email, passwordEncoder.encode("test-password"), role));
	}

	private Competition createCompetition(String name) {
		return competitionRepository.saveAndFlush(new Competition(
				name, LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 3)));
	}
}

package com.project.vdu.team.controller;

import com.project.vdu.competition.Competition;
import com.project.vdu.competition.CompetitionRepository;
import com.project.vdu.competition.CompetitionStatus;
import com.project.vdu.region.Region;
import com.project.vdu.region.RegionRepository;
import com.project.vdu.region.dto.RegionResponse;
import com.project.vdu.team.Team;
import com.project.vdu.team.TeamCompetition;
import com.project.vdu.team.TeamCompetitionRepository;
import com.project.vdu.team.TeamMembership;
import com.project.vdu.team.TeamMembershipRepository;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:team-api-tests;DB_CLOSE_DELAY=-1",
		"spring.flyway.placeholders.bird-name-pattern-ops=",
		"spring.datasource.username=sa",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"app.security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"app.security.jwt.expiration=PT1H"
})
@AutoConfigureMockMvc
class TeamControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoSpyBean
	private TeamRepository teamRepository;

	@Autowired
	private TeamMembershipRepository teamMembershipRepository;

	@Autowired
	private CompetitionRepository competitionRepository;

	@Autowired
	private RegionRepository regionRepository;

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
		Region region = regionRepository.findById(1L).orElseThrow();

		MvcResult result = mockMvc.perform(post("/api/competitions/{competitionId}/teams", competition.getId())
						.header("Authorization", "Bearer " + jwtService.generateToken(user))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Соколи","regionId":%d,"captainId":999,"role":"ADMIN","competitionId":999}
								""".formatted(region.getId())))
				.andExpect(status().isCreated())
				.andReturn();

		String body = result.getResponse().getContentAsString();
		TeamResponse response = objectMapper.readValue(body, TeamResponse.class);
		assertThat(response.id()).isNotNull();
		assertThat(response.name()).isEqualTo("Соколи");
		assertThat(response.createdAt()).isNotNull();
		assertThat(response.competitionId()).isEqualTo(competition.getId());
		assertThat(response.captainUserId()).isEqualTo(user.getId());
		assertThat(response.region().id()).isEqualTo(region.getId());
		assertThat(response.region().name()).isEqualTo(region.getName());
		assertThat(response.competitions()).singleElement()
				.satisfies(association -> assertThat(association.id()).isEqualTo(competition.getId()));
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
				});
		assertThat(teamCompetitionRepository.findAll())
				.singleElement()
				.satisfies(participation -> {
					assertThat(participation.getTeam().getId()).isEqualTo(team.getId());
					assertThat(participation.getCompetition().getId()).isEqualTo(competition.getId());
				});
	}

	@Test
	void regionsEndpointReturnsAllTwentyFiveInUkrainianAlphabeticalOrder() throws Exception {
		User user = createUser(UserRole.USER, "regions@example.com");
		MvcResult result = mockMvc.perform(get("/api/regions")
						.header("Authorization", "Bearer " + jwtService.generateToken(user)))
				.andExpect(status().isOk())
				.andReturn();
		RegionResponse[] regions = objectMapper.readValue(
				result.getResponse().getContentAsString(), RegionResponse[].class);

		assertThat(regions).hasSize(25);
		assertThat(regions).allSatisfy(region -> {
			assertThat(region.id()).isNotNull();
			assertThat(region.name()).isNotBlank();
		});
		assertThat(regions).extracting(RegionResponse::name).containsExactly(
				"АР Крим", "Вінницька область", "Волинська область", "Дніпропетровська область", "Донецька область",
				"Житомирська область", "Закарпатська область", "Запорізька область", "Івано-Франківська область",
				"Київська область", "Кіровоградська область", "Луганська область", "Львівська область", "Миколаївська область",
				"Одеська область", "Полтавська область", "Рівненська область", "Сумська область", "Тернопільська область",
				"Харківська область", "Херсонська область", "Хмельницька область", "Черкаська область", "Чернівецька область",
				"Чернігівська область");
		mockMvc.perform(get("/api/regions")).andExpect(status().isUnauthorized());
	}

	@Test
	void endpointRequiresAuthenticationAndAllowsUserOrAdmin() throws Exception {
		Competition competition = createCompetition("Birding Day");
		User user = createUser(UserRole.USER, "member@example.com");
		User admin = createUser(UserRole.ADMIN, "admin@example.com");
		Long regionId = regionRepository.findById(1L).orElseThrow().getId();

		mockMvc.perform(post("/api/competitions/{competitionId}/teams", competition.getId())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"No token","regionId":1}
								"""))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/competitions/{competitionId}/teams", competition.getId())
						.header("Authorization", "Bearer " + jwtService.generateToken(admin))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Admin team","regionId":%d}
								""".formatted(regionId)))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/competitions/{competitionId}/teams", competition.getId())
						.header("Authorization", "Bearer " + jwtService.generateToken(user))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"User team","regionId":%d}
								""".formatted(regionId)))
				.andExpect(status().isCreated());
	}

	@Test
	void teamNamesAreTrimmedAndUniqueRegardlessOfCaseOrCompetition() throws Exception {
		User firstCaptain = createUser(UserRole.USER, "first-captain@example.com");
		User secondCaptain = createUser(UserRole.USER, "second-captain@example.com");
		Competition firstCompetition = createCompetition("First competition");
		Competition secondCompetition = createCompetition("Second competition");
		Long regionId = regionRepository.findById(1L).orElseThrow().getId();
		String firstCaptainToken = jwtService.generateToken(firstCaptain);
		String secondCaptainToken = jwtService.generateToken(secondCaptain);

		MvcResult created = mockMvc.perform(post(
						"/api/competitions/{competitionId}/teams", firstCompetition.getId())
						.header("Authorization", "Bearer " + firstCaptainToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"  Bird Watchers  ","regionId":%d}
								""".formatted(regionId)))
				.andExpect(status().isCreated())
				.andReturn();
		TeamResponse response = objectMapper.readValue(
				created.getResponse().getContentAsString(), TeamResponse.class);
		assertThat(response.name()).isEqualTo("Bird Watchers");
		assertThat(teamRepository.findById(response.id()).orElseThrow().getName())
				.isEqualTo("Bird Watchers");

		for (String duplicateName : new String[] {"bird watchers", "BIRD WATCHERS", "  bird watchers  "}) {
			mockMvc.perform(post("/api/competitions/{competitionId}/teams", secondCompetition.getId())
							.header("Authorization", "Bearer " + secondCaptainToken)
							.contentType(MediaType.APPLICATION_JSON)
							.content("""
									{"name":"%s","regionId":%d}
									""".formatted(duplicateName, regionId)))
					.andExpect(status().isConflict())
					.andExpect(result -> assertThat(result.getResponse().getContentAsString())
							.contains("Team name is already taken"));
		}

		assertThat(teamRepository.count()).isEqualTo(1);
	}

	@Test
	void databaseUniqueConstraintIsReturnedAsTeamNameConflictWhenPrecheckMisses() throws Exception {
		User captain = createUser(UserRole.USER, "race-captain@example.com");
		User otherCaptain = createUser(UserRole.USER, "other-race-captain@example.com");
		Competition competition = createCompetition("Birding Day");
		Long regionId = regionRepository.findById(1L).orElseThrow().getId();
		createTeam(captain, competition, regionId, "Race Team");
		doReturn(false).when(teamRepository).existsByNameIgnoreCase(anyString());

		mockMvc.perform(post("/api/competitions/{competitionId}/teams", competition.getId())
						.header("Authorization", "Bearer " + jwtService.generateToken(otherCaptain))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"race team","regionId":%d}
								""".formatted(regionId)))
				.andExpect(status().isConflict())
				.andExpect(result -> assertThat(result.getResponse().getContentAsString())
						.contains("Team name is already taken"));
		assertThat(teamRepository.count()).isEqualTo(1);
	}

	@Test
	void blankNameIsRejectedAndMissingCompetitionReturnsNotFound() throws Exception {
		User user = createUser(UserRole.USER, "member@example.com");
		Competition competition = createCompetition("Birding Day");
		String token = jwtService.generateToken(user);
		Long regionId = regionRepository.findById(1L).orElseThrow().getId();

		mockMvc.perform(post("/api/competitions/{competitionId}/teams", competition.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"  ","regionId":%d}
								""".formatted(regionId)))
				.andExpect(status().isBadRequest());
		mockMvc.perform(post("/api/competitions/{competitionId}/teams", competition.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"No region"}
								"""))
				.andExpect(status().isBadRequest());
		mockMvc.perform(post("/api/competitions/{competitionId}/teams", 999999L)
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"No competition","regionId":%d}
								""".formatted(regionId)))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/competitions/{competitionId}/teams", competition.getId())
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Invalid region","regionId":999999}
								"""))
				.andExpect(status().isNotFound());

		assertThat(teamRepository.count()).isZero();
		assertThat(teamMembershipRepository.count()).isZero();
		assertThat(teamCompetitionRepository.count()).isZero();
	}

	@Test
	void draftCompetitionDoesNotAcceptTeamCreation() throws Exception {
		User user = createUser(UserRole.USER, "member@example.com");
		Competition draft = createDraftCompetition("Draft competition");

		mockMvc.perform(post("/api/competitions/{competitionId}/teams", draft.getId())
						.header("Authorization", "Bearer " + jwtService.generateToken(user))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Not accepted","regionId":1}
								"""))
				.andExpect(status().isConflict());
		assertThat(teamRepository.count()).isZero();
	}

	@Test
	void captainAndAdminCanEditButOtherUsersCannotAndRegionIsValidated() throws Exception {
		User captain = createUser(UserRole.USER, "captain@example.com");
		User otherUser = createUser(UserRole.USER, "other@example.com");
		User admin = createUser(UserRole.ADMIN, "admin@example.com");
		Competition competition = createCompetition("Birding Day");
		Long originalRegionId = regionRepository.findById(1L).orElseThrow().getId();
		Long newRegionId = regionRepository.findById(2L).orElseThrow().getId();
		Long teamId = createTeam(captain, competition, originalRegionId, "Original");

		mockMvc.perform(put("/api/teams/{teamId}", teamId)
						.header("Authorization", "Bearer " + jwtService.generateToken(captain))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Captain update","regionId":%d}
								""".formatted(newRegionId)))
				.andExpect(status().isOk())
				.andExpect(result -> assertThat(result.getResponse().getContentAsString())
						.contains("\"name\":\"Captain update\"", "\"region\":{\"id\":" + newRegionId)
						.contains("\"competitionId\":" + competition.getId()));

		mockMvc.perform(put("/api/teams/{teamId}", teamId)
						.header("Authorization", "Bearer " + jwtService.generateToken(otherUser))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Unauthorized update"}
								"""))
				.andExpect(status().isForbidden());

		mockMvc.perform(put("/api/teams/{teamId}", teamId)
						.header("Authorization", "Bearer " + jwtService.generateToken(admin))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Admin update"}
								"""))
				.andExpect(status().isOk())
				.andExpect(result -> assertThat(result.getResponse().getContentAsString())
						.contains("\"name\":\"Admin update\"", "\"region\":{\"id\":" + newRegionId));

		mockMvc.perform(put("/api/teams/{teamId}", teamId)
						.header("Authorization", "Bearer " + jwtService.generateToken(captain))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Invalid region","regionId":999999}
								"""))
				.andExpect(status().isNotFound());
	}

	@Test
	void teamCanKeepItsNameOrChangeToUniqueNameButNotUseAnotherTeamsName() throws Exception {
		User firstCaptain = createUser(UserRole.USER, "first-captain@example.com");
		User secondCaptain = createUser(UserRole.USER, "second-captain@example.com");
		Competition competition = createCompetition("Birding Day");
		Long firstRegionId = regionRepository.findById(1L).orElseThrow().getId();
		Long secondRegionId = regionRepository.findById(2L).orElseThrow().getId();
		Long firstTeamId = createTeam(firstCaptain, competition, firstRegionId, "First Team");
		createTeam(secondCaptain, competition, secondRegionId, "Other Team");
		String token = jwtService.generateToken(firstCaptain);

		mockMvc.perform(put("/api/teams/{teamId}", firstTeamId)
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"  FIRST TEAM  ","regionId":%d}
								""".formatted(secondRegionId)))
				.andExpect(status().isOk())
				.andExpect(result -> assertThat(result.getResponse().getContentAsString())
						.contains("\"name\":\"FIRST TEAM\"", "\"region\":{\"id\":" + secondRegionId));

		mockMvc.perform(put("/api/teams/{teamId}", firstTeamId)
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":" other team "}
								"""))
				.andExpect(status().isConflict())
				.andExpect(result -> assertThat(result.getResponse().getContentAsString())
						.contains("Team name is already taken"));

		mockMvc.perform(put("/api/teams/{teamId}", firstTeamId)
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"  Unique Team  "}
								"""))
				.andExpect(status().isOk())
				.andExpect(result -> assertThat(result.getResponse().getContentAsString())
						.contains("\"name\":\"Unique Team\""));
		assertThat(teamRepository.findById(firstTeamId).orElseThrow().getName()).isEqualTo("Unique Team");
	}

	@Test
	void teamDetailsIncludeRegionCompetitionsAndExcludeSensitiveUserData() throws Exception {
		User captain = createUser(UserRole.USER, "secret@example.com");
		Competition firstCompetition = createCompetition("First");
		Competition secondCompetition = createCompetition("Second");
		Long regionId = regionRepository.findById(1L).orElseThrow().getId();
		Long teamId = createTeam(captain, firstCompetition, regionId, "Details team");
		teamCompetitionRepository.saveAndFlush(new TeamCompetition(
				teamRepository.findById(teamId).orElseThrow(), secondCompetition));
		String token = jwtService.generateToken(captain);

		mockMvc.perform(get("/api/teams/{teamId}", teamId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(result -> {
					String body = result.getResponse().getContentAsString();
					assertThat(body).contains("\"name\":\"Details team\"", "\"region\":{\"id\":" + regionId)
							.contains("\"name\":\"First\"", "\"name\":\"Second\"")
							.doesNotContain("password", "passwordHash", "secret@example.com");
				});
		mockMvc.perform(get("/api/teams/{teamId}", 999999L)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/teams/{teamId}", teamId))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void currentUserWithoutTeamGetsNoContentAndMustBeAuthenticated() throws Exception {
		User user = createUser(UserRole.USER, "no-team@example.com");
		Competition competition = createCompetition("No team");

		mockMvc.perform(get("/api/competitions/{competitionId}/my-team", competition.getId())
						.header("Authorization", "Bearer " + jwtService.generateToken(user)))
				.andExpect(status().isNoContent());
		mockMvc.perform(get("/api/competitions/{competitionId}/my-team", competition.getId()))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/competitions/{competitionId}/my-team", 999999L)
						.header("Authorization", "Bearer " + jwtService.generateToken(user)))
				.andExpect(status().isNotFound());
	}

	@Test
	void currentUserGetsTheirTeamAndMembershipRoleForTheRequestedCompetition() throws Exception {
		User captain = createUser(UserRole.USER, "captain@example.com");
		Competition competition = createCompetition("My team");
		Long regionId = regionRepository.findById(1L).orElseThrow().getId();
		Long teamId = createTeam(captain, competition, regionId, "Team for me");

		mockMvc.perform(get("/api/competitions/{competitionId}/my-team", competition.getId())
						.header("Authorization", "Bearer " + jwtService.generateToken(captain)))
				.andExpect(status().isOk())
				.andExpect(result -> assertThat(result.getResponse().getContentAsString())
						.contains("\"teamId\":" + teamId)
						.contains("\"teamName\":\"Team for me\"")
						.contains("\"region\":{\"id\":" + regionId)
						.doesNotContain("password", "captain@example.com"));
	}

	@Test
	void membershipInAnotherCompetitionDoesNotAffectTeamLookupOrCreation() throws Exception {
		User captain = createUser(UserRole.USER, "multi-competition@example.com");
		Competition firstCompetition = createCompetition("First competition");
		Competition secondCompetition = createCompetition("Second competition");
		Long regionId = regionRepository.findById(1L).orElseThrow().getId();
		createTeam(captain, firstCompetition, regionId, "First team");

		mockMvc.perform(get("/api/competitions/{competitionId}/my-team", secondCompetition.getId())
						.header("Authorization", "Bearer " + jwtService.generateToken(captain)))
				.andExpect(status().isNoContent());

		Long secondTeamId = createTeam(captain, secondCompetition, regionId, "Second team");
		mockMvc.perform(get("/api/competitions/{competitionId}/my-team", secondCompetition.getId())
						.header("Authorization", "Bearer " + jwtService.generateToken(captain)))
				.andExpect(status().isOk())
				.andExpect(result -> assertThat(result.getResponse().getContentAsString())
						.contains("\"teamId\":" + secondTeamId)
						.contains("\"teamName\":\"Second team\""));
	}

	@Test
	void currentUserCannotCreateASecondTeamInTheSameCompetition() throws Exception {
		User captain = createUser(UserRole.USER, "one-team@example.com");
		Competition competition = createCompetition("Single team");
		Long regionId = regionRepository.findById(1L).orElseThrow().getId();
		createTeam(captain, competition, regionId, "First team");

		mockMvc.perform(post("/api/competitions/{competitionId}/teams", competition.getId())
						.header("Authorization", "Bearer " + jwtService.generateToken(captain))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Second team","regionId":%d}
								""".formatted(regionId)))
				.andExpect(status().isConflict())
				.andExpect(result -> assertThat(result.getResponse().getContentAsString())
						.contains("User already belongs to a team in this competition"));

		assertThat(teamRepository.count()).isEqualTo(1);
		assertThat(teamMembershipRepository.count()).isEqualTo(1);
		assertThat(teamCompetitionRepository.count()).isEqualTo(1);
	}

	@Test
	void administratorRoleIsReturnedWhenAdministratorBelongsToTheTeam() throws Exception {
		User admin = createUser(UserRole.ADMIN, "team-admin@example.com");
		Competition competition = createCompetition("Admin team");
		Long regionId = regionRepository.findById(1L).orElseThrow().getId();
		createTeam(admin, competition, regionId, "Admin's team");

		mockMvc.perform(get("/api/competitions/{competitionId}/my-team", competition.getId())
						.header("Authorization", "Bearer " + jwtService.generateToken(admin)))
				.andExpect(status().isOk())
				.andExpect(result -> assertThat(result.getResponse().getContentAsString())
						.contains("\"role\":\"ADMIN\""));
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
		Long regionId = regionRepository.findById(1L).orElseThrow().getId();
		doThrow(new IllegalStateException("simulated participation persistence failure"))
				.when(teamCompetitionRepository)
				.saveAndFlush(any(TeamCompetition.class));

		assertThatThrownBy(() -> teamService.create(
				competition.getId(),
				new com.project.vdu.team.dto.CreateTeamRequest("Atomic Team", regionId),
				user.getId().toString()))
				.isInstanceOf(InvalidDataAccessApiUsageException.class);

		assertThat(teamRepository.count()).isZero();
		assertThat(teamMembershipRepository.count()).isZero();
		assertThat(teamCompetitionRepository.count()).isZero();
	}

	@Test
	void membershipDatabaseConstraintRejectsDuplicateTeamUserMembership() {
		User captain = createUser(UserRole.USER, "captain@example.com");
		Team team = teamRepository.saveAndFlush(new Team("Unique membership"));
		teamMembershipRepository.saveAndFlush(new TeamMembership(team, captain));
		teamMembershipRepository.flush();

		assertThatThrownBy(() -> teamMembershipRepository.saveAndFlush(
				new TeamMembership(team, captain)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void databaseConstraintRejectsCaseInsensitiveTeamNameDuplicates() {
		Team first = teamRepository.saveAndFlush(new Team("  Database Team  "));
		assertThat(first.getName()).isEqualTo("Database Team");

		assertThatThrownBy(() -> teamRepository.saveAndFlush(new Team("DATABASE TEAM")))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	private Long createTeam(User captain, Competition competition, Long regionId, String name) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/competitions/{competitionId}/teams", competition.getId())
						.header("Authorization", "Bearer " + jwtService.generateToken(captain))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"%s","regionId":%d}
								""".formatted(name, regionId)))
				.andExpect(status().isCreated())
				.andReturn();
		return objectMapper.readValue(result.getResponse().getContentAsString(), TeamResponse.class).id();
	}

	private User createUser(UserRole role, String email) {
		return userRepository.saveAndFlush(
				new User(email, passwordEncoder.encode("test-password"), role));
	}

	private Competition createCompetition(String name) {
		Competition competition = new Competition(name, LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 3));
		competition.update(name, LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 3),
				CompetitionStatus.PUBLISHED);
		return competitionRepository.saveAndFlush(competition);
	}

	private Competition createDraftCompetition(String name) {
		return competitionRepository.saveAndFlush(new Competition(
				name, LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 3)));
	}
}

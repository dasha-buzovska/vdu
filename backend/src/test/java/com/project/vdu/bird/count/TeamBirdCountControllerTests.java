package com.project.vdu.bird.count;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.project.vdu.bird.Bird;
import com.project.vdu.bird.BirdRepository;
import com.project.vdu.bird.count.dto.TeamBirdCountSyncItemRequest;
import com.project.vdu.bird.count.dto.TeamBirdCountSyncRequest;
import com.project.vdu.competition.Competition;
import com.project.vdu.competition.CompetitionRepository;
import com.project.vdu.security.service.JwtService;
import com.project.vdu.team.Team;
import com.project.vdu.team.TeamCompetition;
import com.project.vdu.team.TeamCompetitionRepository;
import com.project.vdu.team.TeamMembership;
import com.project.vdu.team.TeamMembershipRepository;
import com.project.vdu.team.TeamRepository;
import com.project.vdu.user.User;
import com.project.vdu.user.UserRepository;
import com.project.vdu.user.UserRole;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:team-bird-count-sync-tests;DB_CLOSE_DELAY=-1",
		"spring.flyway.placeholders.bird-name-pattern-ops=",
		"spring.datasource.username=sa",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"app.security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"app.security.jwt.expiration=PT1H",
		"app.frontend.base-url=http://localhost:5173"
})
@AutoConfigureMockMvc
class TeamBirdCountControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private TeamRepository teamRepository;

	@Autowired
	private TeamMembershipRepository membershipRepository;

	@Autowired
	private CompetitionRepository competitionRepository;

	@Autowired
	private TeamCompetitionRepository teamCompetitionRepository;

	@Autowired
	private BirdRepository birdRepository;

	@Autowired
	private BirdCountRepository birdCountRepository;

	private User captain;
	private User outsider;
	private Team team;
	private Competition competition;
	private TeamCompetition teamCompetition;
	private Bird bird;
	private Bird secondBird;
	private Bird thirdBird;
	private Bird newBird;
	private Bird anotherNewBird;
	private BirdCount existingCount;
	private BirdCount secondCount;
	private BirdCount omittedCount;

	@BeforeEach
	void setUp() {
		birdCountRepository.deleteAllInBatch();
		teamCompetitionRepository.deleteAllInBatch();
		membershipRepository.deleteAllInBatch();
		teamRepository.deleteAllInBatch();
		competitionRepository.deleteAllInBatch();
		birdRepository.deleteAllInBatch();
		userRepository.deleteAllInBatch();

		captain = userRepository.save(new User("captain@example.com", "hash", UserRole.USER));
		outsider = userRepository.save(new User("outsider@example.com", "hash", UserRole.USER));
		team = teamRepository.save(new Team("Team"));
		membershipRepository.save(new TeamMembership(team, captain));
		competition = competitionRepository.save(new Competition(
				"Competition", LocalDate.now().minusDays(1), LocalDate.now().plusDays(1)));
		teamCompetition = teamCompetitionRepository.save(new TeamCompetition(team, competition));

		bird = birdRepository.save(new Bird("Bird", "Latin bird"));
		secondBird = birdRepository.save(new Bird("Second bird", "Latin second"));
		thirdBird = birdRepository.save(new Bird("Third bird", "Latin third"));
		newBird = birdRepository.save(new Bird("New bird", "Latin new"));
		anotherNewBird = birdRepository.save(new Bird("Another new bird", "Latin another new"));
		existingCount = birdCountRepository.save(new BirdCount(teamCompetition, bird, 5));
		secondCount = birdCountRepository.save(new BirdCount(teamCompetition, secondBird, 9));
		omittedCount = birdCountRepository.save(new BirdCount(teamCompetition, thirdBird, 11));
	}

	@Test
	void synchronizesExistingAndNewCountsAndDeletesOmittedRecords() throws Exception {
		synchronize(captain,
				item(bird, 7),
				item(secondBird, 10),
				item(newBird, 3),
				item(anotherNewBird, 4))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(4)))
				.andExpect(jsonPath("$[0].birdId").value(bird.getId()))
				.andExpect(jsonPath("$[0].count").value(7))
				.andExpect(jsonPath("$[1].birdId").value(secondBird.getId()))
				.andExpect(jsonPath("$[1].count").value(10))
				.andExpect(jsonPath("$[2].birdId").value(newBird.getId()))
				.andExpect(jsonPath("$[2].count").value(3))
				.andExpect(jsonPath("$[3].birdId").value(anotherNewBird.getId()))
				.andExpect(jsonPath("$[3].count").value(4));

		org.assertj.core.api.Assertions.assertThat(birdCountRepository.findById(existingCount.getId()))
				.get().extracting(BirdCount::getCount).isEqualTo(7);
		org.assertj.core.api.Assertions.assertThat(birdCountRepository.findById(secondCount.getId()))
				.get().extracting(BirdCount::getCount).isEqualTo(10);
		org.assertj.core.api.Assertions.assertThat(birdCountRepository.findById(omittedCount.getId())).isEmpty();
		org.assertj.core.api.Assertions.assertThat(
				birdCountRepository.findByTeamCompetition_IdAndBird_Id(teamCompetition.getId(), newBird.getId()))
				.get().extracting(BirdCount::getCount).isEqualTo(3);
		org.assertj.core.api.Assertions.assertThat(
				birdCountRepository.findByTeamCompetition_IdAndBird_Id(teamCompetition.getId(), anotherNewBird.getId()))
				.get().extracting(BirdCount::getCount).isEqualTo(4);
	}

	@Test
	void retainsZeroCountAndEmptyListDeletesEveryCount() throws Exception {
		synchronize(captain, item(bird, 0), item(newBird, 2))
				.andExpect(status().isOk());

		org.assertj.core.api.Assertions.assertThat(
				birdCountRepository.findByTeamCompetition_IdAndBird_Id(teamCompetition.getId(), bird.getId()))
				.get().extracting(BirdCount::getCount).isEqualTo(0);

		synchronize(captain)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));
		org.assertj.core.api.Assertions.assertThat(
				birdCountRepository.findAllByTeamCompetition_IdOrderByBird_NameUk(teamCompetition.getId())).isEmpty();
	}

	@Test
	void rejectsDuplicateBirdIdsWithoutChangingExistingCounts() throws Exception {
		synchronize(captain, item(bird, 1), item(bird, 2))
				.andExpect(status().isBadRequest());

		org.assertj.core.api.Assertions.assertThat(birdCountRepository.findById(existingCount.getId()))
				.get().extracting(BirdCount::getCount).isEqualTo(5);
		org.assertj.core.api.Assertions.assertThat(birdCountRepository.existsById(omittedCount.getId())).isTrue();
	}

	@Test
	void rejectsUnknownBirdAndRollsBackWholeSynchronization() throws Exception {
		TeamBirdCountSyncRequest request = new TeamBirdCountSyncRequest(
				team.getId(), competition.getId(), List.of(
						new TeamBirdCountSyncItemRequest(bird.getId(), 1),
						new TeamBirdCountSyncItemRequest(999999L, 2)));

		mockMvc.perform(put(path()).header("Authorization", bearer(captain))
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(request)))
				.andExpect(status().isNotFound());

		org.assertj.core.api.Assertions.assertThat(birdCountRepository.findById(existingCount.getId()))
				.get().extracting(BirdCount::getCount).isEqualTo(5);
		org.assertj.core.api.Assertions.assertThat(birdCountRepository.existsById(omittedCount.getId())).isTrue();
	}

	@Test
	void rejectsNegativeQuantity() throws Exception {
		TeamBirdCountSyncRequest request = new TeamBirdCountSyncRequest(
				team.getId(), competition.getId(),
				List.of(new TeamBirdCountSyncItemRequest(bird.getId(), -1)));

		mockMvc.perform(put(path()).header("Authorization", bearer(captain))
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(request)))
				.andExpect(status().isBadRequest());

		org.assertj.core.api.Assertions.assertThat(birdCountRepository.findById(existingCount.getId()))
				.get().extracting(BirdCount::getCount).isEqualTo(5);
	}

	@Test
	void rejectsIdsThatDoNotMatchPathTeamCompetition() throws Exception {
		TeamBirdCountSyncRequest wrongTeam = new TeamBirdCountSyncRequest(
				team.getId() + 1, competition.getId(),
				List.of(new TeamBirdCountSyncItemRequest(bird.getId(), 1)));

		mockMvc.perform(put(path()).header("Authorization", bearer(captain))
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(wrongTeam)))
				.andExpect(status().isBadRequest());

		TeamBirdCountSyncRequest wrongCompetition = new TeamBirdCountSyncRequest(
				team.getId(), competition.getId() + 1,
				List.of(new TeamBirdCountSyncItemRequest(bird.getId(), 1)));
		mockMvc.perform(put(path()).header("Authorization", bearer(captain))
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(wrongCompetition)))
				.andExpect(status().isBadRequest());

		org.assertj.core.api.Assertions.assertThat(birdCountRepository.findById(existingCount.getId()))
				.get().extracting(BirdCount::getCount).isEqualTo(5);
	}

	@Test
	void authorizesUserCaptainAndAdminButRejectsOtherUsersAndAnonymousRequests() throws Exception {
		synchronize(captain, item(bird, 6)).andExpect(status().isOk());
		synchronize(outsider, item(bird, 4)).andExpect(status().isForbidden());

		User admin = userRepository.save(new User("admin@example.com", "hash", UserRole.ADMIN));
		synchronize(admin, item(bird, 8)).andExpect(status().isOk());

		mockMvc.perform(put(path())
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(syncRequest())))
				.andExpect(status().isUnauthorized());
	}

	private ResultActions synchronize(User user, TeamBirdCountSyncItemRequest... items) throws Exception {
		return mockMvc.perform(put(path())
				.header("Authorization", bearer(user))
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(syncRequest(items))));
	}

	private TeamBirdCountSyncRequest syncRequest(TeamBirdCountSyncItemRequest... items) {
		return new TeamBirdCountSyncRequest(team.getId(), competition.getId(), List.of(items));
	}

	private TeamBirdCountSyncItemRequest item(Bird bird, int quantity) {
		return new TeamBirdCountSyncItemRequest(bird.getId(), quantity);
	}

	private String path() {
		return "/api/teams/" + team.getId() + "/competitions/" + competition.getId() + "/bird-counts";
	}

	private String bearer(User user) {
		return "Bearer " + jwtService.generateToken(user);
	}
}

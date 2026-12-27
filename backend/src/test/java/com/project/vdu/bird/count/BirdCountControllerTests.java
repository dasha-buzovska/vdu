package com.project.vdu.bird.count;

import com.project.vdu.bird.Bird;
import com.project.vdu.bird.BirdRepository;
import com.project.vdu.bird.count.dto.BirdCountItemRequest;
import com.project.vdu.bird.count.dto.BirdCountItemResponse;
import com.project.vdu.bird.count.dto.BirdCountRequest;
import com.project.vdu.bird.count.dto.BirdCountResponse;
import com.project.vdu.competition.Competition;
import com.project.vdu.competition.CompetitionRepository;
import com.project.vdu.competition.CompetitionStatus;
import com.project.vdu.team.Team;
import com.project.vdu.team.TeamCompetition;
import com.project.vdu.team.TeamCompetitionRepository;
import com.project.vdu.team.TeamMembership;
import com.project.vdu.team.TeamMembershipRepository;
import com.project.vdu.team.TeamParticipation;
import com.project.vdu.team.TeamParticipationRepository;
import com.project.vdu.team.TeamRepository;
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
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:bird-count-api-tests;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
		"spring.flyway.placeholders.bird-name-pattern-ops=",
		"spring.datasource.username=sa",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"app.security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"app.security.jwt.expiration=PT1H",
		"app.frontend.base-url=http://localhost:5173"
})
@AutoConfigureMockMvc
class BirdCountControllerTests {
	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private BirdCountRepository birdCountRepository;

	@Autowired
	private BirdRepository birdRepository;

	@Autowired
	private TeamParticipationRepository participationRepository;

	@Autowired
	private TeamCompetitionRepository teamCompetitionRepository;

	@Autowired
	private TeamMembershipRepository membershipRepository;

	@Autowired
	private TeamRepository teamRepository;

	@Autowired
	private CompetitionRepository competitionRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private ObjectMapper objectMapper;

	@BeforeEach
	void clearData() {
		birdCountRepository.deleteAllInBatch();
		participationRepository.deleteAllInBatch();
		teamCompetitionRepository.deleteAllInBatch();
		membershipRepository.deleteAllInBatch();
		teamRepository.deleteAllInBatch();
		competitionRepository.deleteAllInBatch();
		birdRepository.deleteAllInBatch();
		userRepository.deleteAllInBatch();
	}

	@Test
	void anonymousBatchCreatesAndIncrementsBirdCounts() throws Exception {
		Fixture fixture = createFixture("active-token", today(), today());
		Bird secondBird = birdRepository.saveAndFlush(new Bird("Дятел", "Dendrocopos"));

		BirdCountResponse first = objectMapper.readValue(
				submit(fixture.token(), fixture,
						new BirdCountItemRequest(fixture.bird().getId(), 3),
						new BirdCountItemRequest(secondBird.getId(), 5))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString(), BirdCountResponse.class);
		assertThat(first.birds()).containsExactly(
				new BirdCountItemResponse(fixture.bird().getId(), 3, 3),
				new BirdCountItemResponse(secondBird.getId(), 5, 5));

		BirdCountResponse second = objectMapper.readValue(
				submit(fixture.token(), fixture,
						new BirdCountItemRequest(fixture.bird().getId(), 2),
						new BirdCountItemRequest(secondBird.getId(), 1))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString(), BirdCountResponse.class);
		assertThat(second.birds()).containsExactly(
				new BirdCountItemResponse(fixture.bird().getId(), 2, 5),
				new BirdCountItemResponse(secondBird.getId(), 1, 6));
		assertThat(birdCountRepository.findAll()).hasSize(2);
	}

	@Test
	void rejectsInvalidExpiredAndUnknownBirdTokensOrBirds() throws Exception {
		Fixture fixture = createFixture("valid-token", today(), today());

		submit("invalid-token", fixture, new BirdCountItemRequest(fixture.bird().getId(), 1))
				.andExpect(status().isNotFound());
		submit(fixture.token(), fixture, new BirdCountItemRequest(999999L, 1))
				.andExpect(status().isNotFound());

		TeamParticipation invitation = participationRepository
				.findByTeamCompetition_Id(fixture.teamCompetition().getId())
				.orElseThrow();
		invitation.replace(
				hashToken("expired-token"),
				Instant.now().minusSeconds(7200),
				Instant.now().minusSeconds(3600),
				fixture.creator());
		participationRepository.saveAndFlush(invitation);
		assertThat(birdCountRepository.count()).isZero();
	}

	@Test
	void rejectsNonPositiveAndMalformedQuantities() throws Exception {
		Fixture fixture = createFixture("quantity-token", today(), today());
		for (String quantity : List.of("0", "-1", "\"many\"")) {
			mockMvc.perform(post(endpoint(fixture.token()))
							.contentType(MediaType.APPLICATION_JSON)
							.content("""
									{"teamId":%d,"competitionId":%d,"birds":[{"birdId":%d,"quantity":%s}]}
									""".formatted(fixture.teamCompetition().getTeam().getId(),
									fixture.teamCompetition().getCompetition().getId(),
									fixture.bird().getId(), quantity)))
					.andExpect(status().isBadRequest());
		}
		assertThat(birdCountRepository.count()).isZero();
	}

	@Test
	void invalidBirdRollsBackEntireBatch() throws Exception {
		Fixture fixture = createFixture("rollback-token", today(), today());
		Bird secondBird = birdRepository.saveAndFlush(new Bird("Сойка", "Garrulus glandarius"));
		submit(fixture.token(), fixture,
				new BirdCountItemRequest(fixture.bird().getId(), 2),
				new BirdCountItemRequest(secondBird.getId(), 4),
				new BirdCountItemRequest(999999L, 1))
				.andExpect(status().isNotFound());
		assertThat(birdCountRepository.count()).isZero();
	}

	@Test
	void submissionRequiresCompetitionDateStatusInProgress() throws Exception {
		Fixture notStarted = createFixture("future-token", today().plusDays(1), today().plusDays(1));
		Fixture finished = createFixture("past-token", today().minusDays(2), today().minusDays(1));
		Fixture active = createFixture("today-token", today(), today());
		TeamParticipation finishedInvitation = participationRepository
				.findByTeamCompetition_Id(finished.teamCompetition().getId())
				.orElseThrow();
		finishedInvitation.replace(
				hashToken(finished.token()),
				Instant.now().minusSeconds(60),
				Instant.now().plusSeconds(3600),
				finished.creator());
		participationRepository.saveAndFlush(finishedInvitation);

		submit(notStarted.token(), notStarted, new BirdCountItemRequest(notStarted.bird().getId(), 1))
				.andExpect(status().isConflict());
		submit(finished.token(), finished, new BirdCountItemRequest(finished.bird().getId(), 1))
				.andExpect(status().isConflict());
		submit(active.token(), active, new BirdCountItemRequest(active.bird().getId(), 1))
				.andExpect(status().isOk());
		assertThat(birdCountRepository.count()).isEqualTo(1);
	}

	@Test
	void sameBirdIdIsScopedToTheTokenTeamCompetitionAndUniqueConstraintIsEnforced() throws Exception {
		Bird bird = birdRepository.saveAndFlush(new Bird("Синиця", "Parus major"));
		Fixture first = createFixture("first-scope-token", today(), today(), bird);
		Fixture second = createFixture("second-scope-token", today(), today(), bird);

		submit(first.token(), first, new BirdCountItemRequest(bird.getId(), 4)).andExpect(status().isOk());
		assertThat(birdCountRepository.findByTeamCompetition_IdAndBird_Id(
				first.teamCompetition().getId(), bird.getId())).hasValueSatisfying(
				count -> assertThat(count.getCount()).isEqualTo(4));
		assertThat(birdCountRepository.findByTeamCompetition_IdAndBird_Id(
				second.teamCompetition().getId(), bird.getId())).isEmpty();

		assertThatThrownBy(() -> birdCountRepository.saveAndFlush(
				new BirdCount(first.teamCompetition(), bird, 7)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void databaseCheckConstraintRejectsNegativeBirdCounts() {
		Bird bird = birdRepository.saveAndFlush(new Bird("Вільшанка", "Erithacus rubecula"));
		Fixture fixture = createFixture("negative-count-token", today(), today(), bird);

		assertThatThrownBy(() -> birdCountRepository.saveAndFlush(
				new BirdCount(fixture.teamCompetition(), bird, -1)))
				.isInstanceOf(DataIntegrityViolationException.class);
		assertThat(birdCountRepository.count()).isZero();
	}

	private ResultActions submit(
			String token,
			Fixture fixture,
			BirdCountItemRequest... birds) throws Exception {
		return mockMvc.perform(post(endpoint(token))
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(new BirdCountRequest(
						fixture.teamCompetition().getTeam().getId(),
						fixture.teamCompetition().getCompetition().getId(),
						List.of(birds)))));
	}

	private Fixture createFixture(String token, LocalDate startDate, LocalDate endDate) {
		return createFixture(token, startDate, endDate, birdRepository.saveAndFlush(
				new Bird("Птах " + token, "Bird " + token)));
	}

	private Fixture createFixture(String token, LocalDate startDate, LocalDate endDate, Bird bird) {
		User creator = userRepository.saveAndFlush(new User(
				token + "@example.com", passwordEncoder.encode("test-password"), UserRole.USER));
		Competition competition = new Competition(token + " competition", startDate, endDate);
		competition.update(token + " competition", startDate, endDate, CompetitionStatus.PUBLISHED);
		competitionRepository.saveAndFlush(competition);
		Team team = teamRepository.saveAndFlush(new Team(token + " team"));
		membershipRepository.saveAndFlush(
				new TeamMembership(team, creator));
		TeamCompetition teamCompetition = teamCompetitionRepository.saveAndFlush(
				new TeamCompetition(team, competition));
		Instant createdAt = Instant.now().minusSeconds(60);
		participationRepository.saveAndFlush(new TeamParticipation(
				teamCompetition,
				hashToken(token),
				createdAt,
				Instant.now().plusSeconds(3600),
				creator));
		return new Fixture(token, bird, teamCompetition, creator);
	}

	private record Fixture(String token, Bird bird, TeamCompetition teamCompetition, User creator) {
	}

	private static String endpoint(String token) {
		return "/api/team-invitations/%s/bird-counts".formatted(token);
	}

	private static String hashToken(String token) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
					.digest(token.getBytes(StandardCharsets.US_ASCII)));
		} catch (Exception exception) {
			throw new IllegalStateException(exception);
		}
	}

	private static LocalDate today() {
		return LocalDate.now(ZoneOffset.UTC);
	}
}

package com.project.vdu.team.controller;

import com.project.vdu.competition.Competition;
import com.project.vdu.competition.CompetitionParticipationStatus;
import com.project.vdu.competition.CompetitionRepository;
import com.project.vdu.competition.CompetitionStatus;
import com.project.vdu.security.service.JwtService;
import com.project.vdu.team.Team;
import com.project.vdu.team.TeamCompetition;
import com.project.vdu.team.TeamCompetitionRepository;
import com.project.vdu.team.TeamParticipation;
import com.project.vdu.team.TeamParticipationRepository;
import com.project.vdu.team.TeamMembership;
import com.project.vdu.team.TeamMembershipRepository;
import com.project.vdu.team.TeamRepository;
import com.project.vdu.team.dto.TeamInvitationDetailsResponse;
import com.project.vdu.team.dto.TeamInvitationResponse;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:team-invitation-api-tests;DB_CLOSE_DELAY=-1",
		"spring.flyway.placeholders.bird-name-pattern-ops=",
		"spring.datasource.username=sa",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"app.security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"app.security.jwt.expiration=PT1H",
		"app.frontend.base-url=https://frontend.example.test"
})
@AutoConfigureMockMvc
class TeamParticipationControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private TeamParticipationRepository invitationRepository;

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
	private JwtService jwtService;

	@Autowired
	private ObjectMapper objectMapper;

	@BeforeEach
	void clearData() {
		invitationRepository.deleteAllInBatch();
		teamCompetitionRepository.deleteAllInBatch();
		membershipRepository.deleteAllInBatch();
		teamRepository.deleteAllInBatch();
		competitionRepository.deleteAllInBatch();
		userRepository.deleteAllInBatch();
	}

	@Test
	void captainCreatesHashedInvitationAndAnyoneCanResolveItsDetails() throws Exception {
		User captain = createUser(UserRole.USER, "captain@example.com");
		TeamCompetition participation = createParticipation(captain, "Public invitation", today(), today().plusDays(2));

		TeamInvitationResponse response = createInvitation(captain, participation);
		assertThat(response.invitationLink()).startsWith("https://frontend.example.test/join/");
		assertThat(response.expiresAt()).isAfter(Instant.now());
		assertThat(membershipRepository.findAll())
				.singleElement()
				.satisfies(membership -> assertThat(membership.getUser().getId()).isEqualTo(captain.getId()));

		String token = tokenFrom(response);
		TeamParticipation stored = invitationRepository
				.findByTeamCompetition_Id(participation.getId())
				.orElseThrow();
		assertThat(stored.getTokenHash()).hasSize(64).isNotEqualTo(token);

		MvcResult result = mockMvc.perform(get("/api/team-invitations/{token}", token))
				.andExpect(status().isOk())
				.andReturn();
		TeamInvitationDetailsResponse details = objectMapper.readValue(
				result.getResponse().getContentAsString(), TeamInvitationDetailsResponse.class);
		assertThat(details.teamId()).isEqualTo(participation.getTeam().getId());
		assertThat(details.teamName()).isEqualTo("Public invitation");
		assertThat(details.competitionId()).isEqualTo(participation.getCompetition().getId());
		assertThat(details.startDate()).isEqualTo(today());
		assertThat(details.endDate().atStartOfDay(ZoneOffset.UTC).toInstant()).isEqualTo(today().plusDays(2).atStartOfDay(ZoneOffset.UTC).toInstant());
		assertThat(details.status()).isEqualTo(CompetitionParticipationStatus.IN_PROGRESS);
		assertThat(details.expiresAt().truncatedTo(ChronoUnit.MILLIS)).isEqualTo(response.expiresAt().truncatedTo(ChronoUnit.MILLIS));
		assertThat(result.getResponse().getContentAsString())
				.contains("\"status\":\"IN_PROGRESS\"")
				.doesNotContain("tokenHash", "createdBy", "password");
	}

	@Test
	void administratorCanCreateInvitationButUnrelatedUserCannot() throws Exception {
		User captain = createUser(UserRole.USER, "captain@example.com");
		User admin = createUser(UserRole.ADMIN, "admin@example.com");
		User otherUser = createUser(UserRole.USER, "other@example.com");
		TeamCompetition participation = createParticipation(captain, "Protected invitation", today(), today());
		String path = invitationPath(participation);

		mockMvc.perform(post(path)
						.header("Authorization", bearer(otherUser))
						.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isForbidden());

		MvcResult adminResult = mockMvc.perform(post(path)
						.header("Authorization", bearer(admin))
						.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isCreated())
				.andReturn();
		TeamInvitationResponse response = objectMapper.readValue(
				adminResult.getResponse().getContentAsString(), TeamInvitationResponse.class);
		assertThat(response.invitationLink()).contains("/join/");
		assertThat(invitationRepository.findAll())
				.singleElement()
				.satisfies(invitation -> assertThat(invitation.getCreatedBy().getId()).isEqualTo(admin.getId()));
	}

	@Test
	void unauthenticatedUserCannotCreateInvitation() throws Exception {
		User captain = createUser(UserRole.USER, "captain@example.com");
		TeamCompetition participation = createParticipation(captain, "Authenticated creation", today(), today());

		mockMvc.perform(post(invitationPath(participation)).contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void validInvitationCannotBeRegeneratedUntilItExpires() throws Exception {
		User captain = createUser(UserRole.USER, "captain@example.com");
		TeamCompetition participation = createParticipation(captain, "Single active", today(), today().plusDays(1));
		createInvitation(captain, participation);
		TeamParticipation activeInvitation = invitationRepository
				.findByTeamCompetition_Id(participation.getId())
				.orElseThrow();

		mockMvc.perform(post(invitationPath(participation))
						.header("Authorization", bearer(captain)))
				.andExpect(status().isConflict());
		assertThat(invitationRepository.count()).isEqualTo(1);
		assertThat(invitationRepository.findByTeamCompetition_Id(participation.getId()))
				.hasValueSatisfying(invitation -> {
					assertThat(invitation.getTokenHash()).isEqualTo(activeInvitation.getTokenHash());
					assertThat(invitation.getExpiresAt()).isEqualTo(activeInvitation.getExpiresAt());
				});
	}

	@Test
	void invitationsAreScopedToTheTeamCompetitionParticipation() throws Exception {
		User captain = createUser(UserRole.USER, "captain@example.com");
		TeamCompetition firstParticipation = createParticipation(
				captain, "Two competitions", today(), today().plusDays(1));
		Competition secondCompetition = new Competition(
				"Second competition", today(), today().plusDays(1));
		secondCompetition.update(
				"Second competition", today(), today().plusDays(1), CompetitionStatus.PUBLISHED);
		competitionRepository.saveAndFlush(secondCompetition);
		TeamCompetition secondParticipation = teamCompetitionRepository.saveAndFlush(
				new TeamCompetition(firstParticipation.getTeam(), secondCompetition));

		TeamInvitationResponse firstInvitation = createInvitation(captain, firstParticipation);
		TeamInvitationResponse secondInvitation = createInvitation(captain, secondParticipation);

		TeamInvitationDetailsResponse firstDetails = resolveInvitation(firstInvitation);
		TeamInvitationDetailsResponse secondDetails = resolveInvitation(secondInvitation);
		assertThat(firstDetails.teamId()).isEqualTo(secondDetails.teamId());
		assertThat(firstDetails.competitionId()).isNotEqualTo(secondDetails.competitionId());
		assertThat(invitationRepository.count()).isEqualTo(2);
	}

	@Test
	void expiredInvitationReturnsOk() throws Exception {
		User captain = createUser(UserRole.USER, "captain@example.com");
		TeamCompetition participation = createParticipation(captain, "Renewed", today(), today().plusDays(2));
		TeamInvitationResponse firstResponse = createInvitation(captain, participation);
		String firstToken = tokenFrom(firstResponse);
		TeamParticipation stored = invitationRepository
				.findByTeamCompetition_Id(participation.getId())
				.orElseThrow();
		Instant expiredAt = Instant.now().minusSeconds(1);
		stored.replace(stored.getTokenHash(), expiredAt.minusSeconds(3600), expiredAt, captain);
		invitationRepository.saveAndFlush(stored);

		mockMvc.perform(get("/api/team-invitations/{token}", firstToken))
				.andExpect(status().isOk());

		TeamInvitationResponse renewed = createInvitation(captain, participation);
		assertThat(tokenFrom(renewed)).isNotEqualTo(firstToken);
		assertThat(invitationRepository.count()).isEqualTo(1);
	}

	@Test
	void invalidTokenAndNonPublishedOrOutOfPeriodCompetitionsAreRejected() throws Exception {
		mockMvc.perform(get("/api/team-invitations/{token}", "not-a-valid-token"))
				.andExpect(status().isNotFound());

		User captain = createUser(UserRole.USER, "captain@example.com");
		TeamCompetition draftParticipation = createParticipation(
				captain, "Draft competition", today(), today(), CompetitionStatus.DRAFT);
		mockMvc.perform(post(invitationPath(draftParticipation))
						.header("Authorization", bearer(captain)))
				.andExpect(status().isConflict());

		TeamCompetition endedParticipation = createParticipation(
				captain, "Ended competition", today().minusDays(2), today().minusDays(1));
		mockMvc.perform(post(invitationPath(endedParticipation))
						.header("Authorization", bearer(captain)))
				.andExpect(status().isConflict());
	}

	@Test
	void expirationIsCappedAtMidnightUtcAfterTheCompetitionEndDate() throws Exception {
		User captain = createUser(UserRole.USER, "captain@example.com");
		TeamCompetition participation = createParticipation(captain, "Last competition day", today(), today());

		TeamInvitationResponse response = createInvitation(captain, participation);

		assertThat(response.expiresAt())
				.isEqualTo(today().plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant());
	}

	private TeamInvitationResponse createInvitation(User user, TeamCompetition participation) throws Exception {
		MvcResult result = mockMvc.perform(post(invitationPath(participation))
						.header("Authorization", bearer(user))
						.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isCreated())
				.andReturn();
		return objectMapper.readValue(result.getResponse().getContentAsString(), TeamInvitationResponse.class);
	}

	private TeamInvitationDetailsResponse resolveInvitation(TeamInvitationResponse response) throws Exception {
		MvcResult result = mockMvc.perform(get(
						"/api/team-invitations/{token}", tokenFrom(response)))
				.andExpect(status().isOk())
				.andReturn();
		return objectMapper.readValue(
				result.getResponse().getContentAsString(), TeamInvitationDetailsResponse.class);
	}

	private TeamCompetition createParticipation(
			User captain,
			String teamName,
			LocalDate startDate,
			LocalDate endDate) {
		return createParticipation(captain, teamName, startDate, endDate, CompetitionStatus.PUBLISHED);
	}

	private TeamCompetition createParticipation(
			User captain,
			String teamName,
			LocalDate startDate,
			LocalDate endDate,
			CompetitionStatus status) {
		Competition competition = new Competition(teamName + " competition", startDate, endDate);
		competition.update(teamName + " competition", startDate, endDate, status);
		competitionRepository.saveAndFlush(competition);
		Team team = teamRepository.saveAndFlush(new Team(teamName));
		membershipRepository.saveAndFlush(
				new TeamMembership(team, captain));
		return teamCompetitionRepository.saveAndFlush(new TeamCompetition(team, competition));
	}

	private User createUser(UserRole role, String email) {
		return userRepository.saveAndFlush(
				new User(email, passwordEncoder.encode("test-password"), role));
	}

	private String invitationPath(TeamCompetition participation) {
		return "/api/teams/%d/competitions/%d/invitations".formatted(
				participation.getTeam().getId(),
				participation.getCompetition().getId());
	}

	private String bearer(User user) {
		return "Bearer " + jwtService.generateToken(user);
	}

	private static String tokenFrom(TeamInvitationResponse response) {
		return response.invitationLink().substring(response.invitationLink().lastIndexOf('/') + 1);
	}

	private static LocalDate today() {
		return LocalDate.now(ZoneOffset.UTC);
	}
}

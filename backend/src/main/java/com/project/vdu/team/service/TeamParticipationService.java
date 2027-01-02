package com.project.vdu.team.service;

import com.project.vdu.competition.Competition;
import com.project.vdu.competition.CompetitionParticipationStatus;
import com.project.vdu.competition.CompetitionRepository;
import com.project.vdu.competition.CompetitionStatus;
import com.project.vdu.competition.service.CompetitionNotFoundException;
import com.project.vdu.team.TeamCompetition;
import com.project.vdu.team.TeamCompetitionRepository;
import com.project.vdu.team.TeamParticipation;
import com.project.vdu.team.TeamParticipationRepository;
import com.project.vdu.team.TeamMembershipRepository;
import com.project.vdu.team.dto.TeamInvitationDetailsResponse;
import com.project.vdu.team.dto.TeamInvitationResponse;
import com.project.vdu.user.User;
import com.project.vdu.user.UserRepository;
import com.project.vdu.user.UserRole;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class TeamParticipationService {

	private static final SecureRandom SECURE_RANDOM = new SecureRandom();
	private static final Clock UTC_CLOCK = Clock.systemUTC();

	private final TeamCompetitionRepository teamCompetitionRepository;
	private final TeamParticipationRepository teamParticipationRepository;
	private final TeamMembershipRepository teamMembershipRepository;
	private final UserRepository userRepository;
	private final String frontendBaseUrl;
	private final CompetitionRepository competitionRepository;

	public TeamParticipationService(
            TeamCompetitionRepository teamCompetitionRepository,
            TeamParticipationRepository teamParticipationRepository,
            TeamMembershipRepository teamMembershipRepository,
            UserRepository userRepository,
            @Value("${app.frontend.base-url}") String frontendBaseUrl, CompetitionRepository competitionRepository) {
		this.teamCompetitionRepository = teamCompetitionRepository;
		this.teamParticipationRepository = teamParticipationRepository;
		this.teamMembershipRepository = teamMembershipRepository;
		this.userRepository = userRepository;
		this.frontendBaseUrl = frontendBaseUrl;
        this.competitionRepository = competitionRepository;
    }

	@Transactional
	public TeamInvitationResponse create(
			Long teamId,
			Long competitionId,
			String userSubject) {
		User creator = findAuthenticatedUser(userSubject);
		Competition competition = competitionRepository.findById(competitionId)
				.orElseThrow(CompetitionNotFoundException::new);
		TeamCompetition participation = teamCompetitionRepository
				.findByTeam_IdAndCompetition_Id(teamId, competitionId)
				.orElseThrow(TeamCompetitionNotFoundException::new);
		boolean isCaptain = teamMembershipRepository.existsByTeam_IdAndUser_Id(
				teamId, creator.getId());
		if (creator.getRole() != UserRole.ADMIN && !isCaptain) {
			throw new TeamInvitationAccessDeniedException();
		}

		Instant now = Instant.now(UTC_CLOCK);
		if (!isCompetitionOpenForInvitation(competition, now)) {
			throw new TeamInvitationUnavailableException();
		}

		TeamParticipation invitation = teamParticipationRepository
				.findByTeamCompetition_Id(participation.getId())
				.orElse(null);
		if (invitation != null && invitation.getExpiresAt().isAfter(now)) {
			throw new TeamInvitationAlreadyActiveException();
		}

		String token = generateToken();
		Instant expiresAt = calculateExpiration(now, competition.getEndDate());
		if (invitation == null) {
			invitation = new TeamParticipation(
					participation, hashToken(token), now, expiresAt, creator);
		} else {
			invitation.replace(hashToken(token), now, expiresAt, creator);
		}
		teamParticipationRepository.saveAndFlush(invitation);

		String baseUrl = frontendBaseUrl.replaceAll("/+$", "");
		return new TeamInvitationResponse(baseUrl + "/join/" + token, expiresAt);
	}

	@Transactional(readOnly = true)
	public TeamInvitationDetailsResponse findDetails(String token) {
		if (token == null || token.isBlank()) {
			throw new TeamInvitationNotFoundException();
		}
		TeamParticipation invitation = teamParticipationRepository
				.findWithTeamCompetitionByTokenHash(hashToken(token))
				.orElseThrow(TeamInvitationNotFoundException::new);
		TeamCompetition participation = invitation.getTeamCompetition();
		Competition competition = participation.getCompetition();

		return new TeamInvitationDetailsResponse(
				participation.getTeam().getId(),
				participation.getTeam().getName(),
				competition.getId(),
				competition.getName(),
				competition.getStartDate(),
				competition.getEndDate(),
				CompetitionParticipationStatus.fromDates(
						competition.getStartDate(),
						competition.getEndDate(),
						LocalDate.now(UTC_CLOCK)),
				invitation.getExpiresAt());
	}

	@Transactional
	public TeamCompetition resolveActiveTeamCompetitionForBirdCount(String token, Long competitionId) {
		String tokenHash = hashToken(token);
		Competition competition = competitionRepository.findById(competitionId).orElseThrow(CompetitionNotFoundException::new);
		Instant now = Instant.now(UTC_CLOCK);
		isCompetitionOpen(competition, now);
		if (!isCompetitionOpen(competition, now)) {
			throw new BirdCountCompetitionNotInProgressException();
		}
		TeamParticipation invitation = teamParticipationRepository
				.findWithTeamCompetitionByTokenHash(tokenHash)
				.orElseThrow(TeamInvitationNotFoundException::new);
		return teamCompetitionRepository
				.findByIdForUpdate(invitation.getTeamCompetition().getId())
				.orElseThrow(TeamInvitationNotFoundException::new);
	}

	private User findAuthenticatedUser(String userSubject) {
		try {
			long userId = Long.parseLong(userSubject);
			return userRepository.findById(userId)
					.orElseThrow(() -> new BadCredentialsException("Invalid authentication"));
		} catch (NumberFormatException | NullPointerException exception) {
			throw new BadCredentialsException("Invalid authentication");
		}
	}

	private static boolean isCompetitionOpenForInvitation(Competition competition, Instant now) {
		LocalDate currentDate = now.atZone(ZoneOffset.UTC).toLocalDate();
		return competition.getStatus() == CompetitionStatus.PUBLISHED
				&& !currentDate.isAfter(competition.getEndDate());
	}

	private static boolean isCompetitionOpen(Competition competition, Instant now) {
		LocalDate currentDate = now.atZone(ZoneOffset.UTC).toLocalDate();
		return currentDate.isEqual(competition.getStartDate()) && currentDate.isEqual(competition.getEndDate());
	}

	private static Instant calculateExpiration(Instant now, LocalDate endDate) {
		Instant competitionEnd = endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
		Instant invitationLimit = now.plusSeconds(24 * 60 * 60L);
		return invitationLimit.isBefore(competitionEnd) ? invitationLimit : competitionEnd;
	}

	private static String generateToken() {
		byte[] tokenBytes = new byte[32];
		SECURE_RANDOM.nextBytes(tokenBytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
	}

	private static String hashToken(String token) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256")
					.digest(token.getBytes(StandardCharsets.US_ASCII));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is not available", exception);
		}
	}
}

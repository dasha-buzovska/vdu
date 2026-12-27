package com.project.vdu.auth.controller;

import com.project.vdu.bird.service.BirdNameAlreadyExistsException;
import com.project.vdu.bird.service.BirdNotFoundException;
import com.project.vdu.bird.service.BirdReferencedException;
import com.project.vdu.bird.count.BirdCountContextMismatchException;
import com.project.vdu.team.service.BirdCountCompetitionNotInProgressException;
import com.project.vdu.bird.rarity.service.BirdRarityAlreadyExistsException;
import com.project.vdu.bird.rarity.service.BirdRarityNotFoundException;
import com.project.vdu.bird.rarity.service.InvalidBirdRarityException;
import com.project.vdu.competition.service.CompetitionNotFoundException;
import com.project.vdu.competition.service.CompetitionNotOpenForTeamsException;
import com.project.vdu.competition.service.InvalidCompetitionDateRangeException;
import com.project.vdu.competition.service.InvalidCompetitionStatusTransitionException;
import com.project.vdu.auth.service.AdminAlreadyExistsException;
import com.project.vdu.auth.service.EmailAlreadyRegisteredException;
import com.project.vdu.auth.service.InvalidBootstrapTokenException;
import com.project.vdu.region.service.RegionNotFoundException;
import com.project.vdu.team.service.TeamAccessDeniedException;
import com.project.vdu.team.service.TeamCompetitionNotFoundException;
import com.project.vdu.team.service.TeamInvitationAccessDeniedException;
import com.project.vdu.team.service.TeamInvitationAlreadyActiveException;
import com.project.vdu.team.service.TeamInvitationNotFoundException;
import com.project.vdu.team.service.TeamInvitationUnavailableException;
import com.project.vdu.team.service.TeamNameAlreadyExistsException;
import com.project.vdu.team.service.UserAlreadyInCompetitionException;
import com.project.vdu.team.service.TeamNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class AuthExceptionHandler {

	@ExceptionHandler(AuthenticationException.class)
	ProblemDetail handleAuthenticationFailure() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Invalid email or password");
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ProblemDetail handleInvalidRequest() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid request");
	}

	@ExceptionHandler(InvalidBootstrapTokenException.class)
	ProblemDetail handleInvalidBootstrapToken() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Invalid bootstrap token");
	}

	@ExceptionHandler(AdminAlreadyExistsException.class)
	ProblemDetail handleAdminAlreadyExists() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Administrator already exists");
	}

	@ExceptionHandler(EmailAlreadyRegisteredException.class)
	ProblemDetail handleEmailAlreadyRegistered() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Email is already registered");
	}

	@ExceptionHandler(CompetitionNotFoundException.class)
	ProblemDetail handleCompetitionNotFound() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Competition not found");
	}

	@ExceptionHandler(InvalidCompetitionDateRangeException.class)
	ProblemDetail handleInvalidCompetitionDateRange() {
		return ProblemDetail.forStatusAndDetail(
				HttpStatus.BAD_REQUEST, "End date must be on or after start date");
	}

	@ExceptionHandler(InvalidCompetitionStatusTransitionException.class)
	ProblemDetail handleInvalidCompetitionStatusTransition() {
		return ProblemDetail.forStatusAndDetail(
				HttpStatus.CONFLICT, "A published competition cannot be published again or returned to draft");
	}

	@ExceptionHandler(CompetitionNotOpenForTeamsException.class)
	ProblemDetail handleCompetitionNotOpenForTeams() {
		return ProblemDetail.forStatusAndDetail(
				HttpStatus.CONFLICT, "Competition is not published and does not accept teams");
	}

	@ExceptionHandler(RegionNotFoundException.class)
	ProblemDetail handleRegionNotFound() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Region not found");
	}

	@ExceptionHandler(TeamNotFoundException.class)
	ProblemDetail handleTeamNotFound() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Team not found");
	}

	@ExceptionHandler(TeamNameAlreadyExistsException.class)
	ProblemDetail handleTeamNameAlreadyExists() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Team name is already taken");
	}

	@ExceptionHandler(UserAlreadyInCompetitionException.class)
	ProblemDetail handleUserAlreadyInCompetition() {
		return ProblemDetail.forStatusAndDetail(
				HttpStatus.CONFLICT, "User already belongs to a team in this competition");
	}

	@ExceptionHandler(TeamAccessDeniedException.class)
	ProblemDetail handleTeamAccessDenied() {
		return ProblemDetail.forStatusAndDetail(
				HttpStatus.FORBIDDEN, "Only the team captain or an administrator can edit this team");
	}

	@ExceptionHandler(TeamCompetitionNotFoundException.class)
	ProblemDetail handleTeamCompetitionNotFound() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Team competition participation not found");
	}

	@ExceptionHandler(TeamInvitationAccessDeniedException.class)
	ProblemDetail handleTeamInvitationAccessDenied() {
		return ProblemDetail.forStatusAndDetail(
				HttpStatus.FORBIDDEN, "Only the team captain or an administrator can create an invitation");
	}

	@ExceptionHandler(TeamInvitationAlreadyActiveException.class)
	ProblemDetail handleTeamInvitationAlreadyActive() {
		return ProblemDetail.forStatusAndDetail(
				HttpStatus.CONFLICT, "A valid invitation already exists for this team and competition");
	}

	@ExceptionHandler(TeamInvitationUnavailableException.class)
	ProblemDetail handleTeamInvitationUnavailable() {
		return ProblemDetail.forStatusAndDetail(
				HttpStatus.CONFLICT, "Invitations are available only during a published competition");
	}

	@ExceptionHandler(TeamInvitationNotFoundException.class)
	ProblemDetail handleTeamInvitationNotFound() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Invitation not found");
	}

	@ExceptionHandler(BirdCountCompetitionNotInProgressException.class)
	ProblemDetail handleBirdCountCompetitionNotInProgress() {
		return ProblemDetail.forStatusAndDetail(
				HttpStatus.CONFLICT, "Bird counts can only be submitted while the competition is in progress");
	}

	@ExceptionHandler(BirdCountContextMismatchException.class)
	ProblemDetail handleBirdCountContextMismatch() {
		return ProblemDetail.forStatusAndDetail(
				HttpStatus.BAD_REQUEST, "Team or competition does not match the invitation");
	}

	@ExceptionHandler(BirdNotFoundException.class)
	ProblemDetail handleBirdNotFound() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Bird not found");
	}

	@ExceptionHandler(BirdNameAlreadyExistsException.class)
	ProblemDetail handleBirdNameAlreadyExists() {
		return ProblemDetail.forStatusAndDetail(
				HttpStatus.CONFLICT, "A bird with the same Ukrainian or Latin name already exists");
	}

	@ExceptionHandler(BirdReferencedException.class)
	ProblemDetail handleBirdReferenced() {
		return ProblemDetail.forStatusAndDetail(
				HttpStatus.CONFLICT, "This bird cannot be deleted because it is referenced by other records");
	}

	@ExceptionHandler(BirdRarityNotFoundException.class)
	ProblemDetail handleBirdRarityNotFound() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Bird rarity record not found");
	}

	@ExceptionHandler(BirdRarityAlreadyExistsException.class)
	ProblemDetail handleBirdRarityAlreadyExists() {
		return ProblemDetail.forStatusAndDetail(
				HttpStatus.CONFLICT, "A matching rarity record already exists for this bird");
	}

	@ExceptionHandler(InvalidBirdRarityException.class)
	ProblemDetail handleInvalidBirdRarity() {
		return ProblemDetail.forStatusAndDetail(
				HttpStatus.BAD_REQUEST, "RARE must not have a region or season; UNCOMMON requires both");
	}
}

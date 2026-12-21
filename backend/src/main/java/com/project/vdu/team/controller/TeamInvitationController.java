package com.project.vdu.team.controller;

import com.project.vdu.team.dto.TeamInvitationDetailsResponse;
import com.project.vdu.team.dto.TeamInvitationResponse;
import com.project.vdu.team.service.TeamParticipationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class TeamInvitationController {

	private final TeamParticipationService teamParticipationService;

	public TeamInvitationController(TeamParticipationService teamParticipationService) {
		this.teamParticipationService = teamParticipationService;
	}

	@PostMapping("/teams/{teamId}/competitions/{competitionId}/invitations")
	@ResponseStatus(HttpStatus.CREATED)
	public TeamInvitationResponse create(
			@PathVariable Long teamId,
			@PathVariable Long competitionId,
			@AuthenticationPrincipal Jwt jwt) {
		return teamParticipationService.create(
				teamId, competitionId, jwt.getSubject());
	}

	@GetMapping("/team-invitations/{token}")
	public TeamInvitationDetailsResponse findDetails(@PathVariable String token) {
		return teamParticipationService.findDetails(token);
	}
}

package com.project.vdu.team.controller;

import com.project.vdu.team.dto.CreateTeamRequest;
import com.project.vdu.team.dto.TeamResponse;
import com.project.vdu.team.service.TeamService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/competitions/{competitionId}/teams")
public class TeamController {

	private final TeamService teamService;

	public TeamController(TeamService teamService) {
		this.teamService = teamService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public TeamResponse create(
			@PathVariable Long competitionId,
			@Valid @RequestBody CreateTeamRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		return teamService.create(competitionId, request.name(), jwt.getSubject());
	}
}

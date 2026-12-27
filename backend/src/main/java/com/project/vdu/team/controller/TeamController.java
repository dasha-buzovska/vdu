package com.project.vdu.team.controller;

import com.project.vdu.team.dto.CreateTeamRequest;
import com.project.vdu.team.dto.MyTeamResponse;
import com.project.vdu.team.dto.TeamResponse;
import com.project.vdu.team.dto.UpdateTeamRequest;
import com.project.vdu.team.service.TeamService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class TeamController {

	private final TeamService teamService;

	public TeamController(TeamService teamService) {
		this.teamService = teamService;
	}

	@PostMapping("/competitions/{competitionId}/teams")
	@ResponseStatus(HttpStatus.CREATED)
	public TeamResponse create(
			@PathVariable Long competitionId,
			@Valid @RequestBody CreateTeamRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		return teamService.create(competitionId, request, jwt.getSubject());
	}

	@GetMapping("/teams/{teamId}")
	public TeamResponse findById(@PathVariable Long teamId) {
		return teamService.findById(teamId);
	}

	@GetMapping("/competitions/{competitionId}/my-team")
	public ResponseEntity<MyTeamResponse> findMyTeam(
			@PathVariable Long competitionId,
			@AuthenticationPrincipal Jwt jwt) {
		MyTeamResponse myTeam = teamService.findMyTeam(competitionId, jwt.getSubject());
		return myTeam == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(myTeam);
	}

	@PutMapping("/teams/{teamId}")
	public TeamResponse update(
			@PathVariable Long teamId,
			@Valid @RequestBody UpdateTeamRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		return teamService.update(teamId, request, jwt.getSubject());
	}
}

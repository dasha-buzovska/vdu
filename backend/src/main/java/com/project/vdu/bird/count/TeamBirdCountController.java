package com.project.vdu.bird.count;

import com.project.vdu.bird.count.dto.BirdCountDetailsResponse;
import com.project.vdu.bird.count.dto.TeamBirdCountSyncRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/teams/{teamId}/competitions/{competitionId}/bird-counts")
public class TeamBirdCountController {

	private final BirdCountService birdCountService;

	public TeamBirdCountController(BirdCountService birdCountService) {
		this.birdCountService = birdCountService;
	}

	@PutMapping
	public List<BirdCountDetailsResponse> synchronize(
			@PathVariable Long teamId,
			@PathVariable Long competitionId,
			@Valid @RequestBody TeamBirdCountSyncRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		return birdCountService.synchronizeForTeam(teamId, competitionId, request, jwt.getSubject());
	}
}

package com.project.vdu.bird.count;

import com.project.vdu.bird.count.dto.BirdCountRequest;
import com.project.vdu.bird.count.dto.BirdCountResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/team-invitations/{token}/bird-counts")
public class BirdCountController {

	private final BirdCountService birdCountService;

	public BirdCountController(BirdCountService birdCountService) {
		this.birdCountService = birdCountService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.OK)
	public BirdCountResponse add(
			@PathVariable @NotBlank String token,
			@Valid @RequestBody BirdCountRequest request) {
		return birdCountService.add(token, request);
	}
}

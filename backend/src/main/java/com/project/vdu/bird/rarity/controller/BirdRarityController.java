package com.project.vdu.bird.rarity.controller;

import com.project.vdu.bird.rarity.dto.BirdRarityRequest;
import com.project.vdu.bird.rarity.dto.BirdRarityResponse;
import com.project.vdu.bird.rarity.service.BirdRarityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/birds/{birdId}/rarities")
public class BirdRarityController {

	private final BirdRarityService birdRarityService;

	public BirdRarityController(BirdRarityService birdRarityService) {
		this.birdRarityService = birdRarityService;
	}

	@GetMapping
	public List<BirdRarityResponse> findAll(@PathVariable Long birdId) {
		return birdRarityService.findAll(birdId);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public BirdRarityResponse create(
			@PathVariable Long birdId,
			@Valid @RequestBody BirdRarityRequest request) {
		return birdRarityService.create(birdId, request);
	}

	@PutMapping("/{rarityId}")
	public BirdRarityResponse update(
			@PathVariable Long birdId,
			@PathVariable Long rarityId,
			@Valid @RequestBody BirdRarityRequest request) {
		return birdRarityService.update(birdId, rarityId, request);
	}

	@DeleteMapping("/{rarityId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Long birdId, @PathVariable Long rarityId) {
		birdRarityService.delete(birdId, rarityId);
	}
}

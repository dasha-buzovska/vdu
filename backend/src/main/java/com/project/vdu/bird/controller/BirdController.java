package com.project.vdu.bird.controller;

import com.project.vdu.bird.dto.BirdRequest;
import com.project.vdu.bird.dto.BirdResponse;
import com.project.vdu.bird.rarity.dto.BirdCatalogResponse;
import com.project.vdu.bird.service.BirdService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/birds")
public class BirdController {

	private final BirdService birdService;

	public BirdController(BirdService birdService) {
		this.birdService = birdService;
	}

	@GetMapping
	public List<BirdResponse> findAll(@RequestParam(required = false) String search) {
		return birdService.findAll(search);
	}

	@GetMapping("/catalog")
	public List<BirdCatalogResponse> findAdminCatalog(@RequestParam(required = false) String search) {
		return birdService.findBirdsWithRarityStatus(search);
	}

	@PostMapping
	public ResponseEntity<BirdResponse> create(@Valid @RequestBody BirdRequest request) {
		BirdResponse bird = birdService.create(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(bird);
	}

	@PutMapping("/{id}")
	public BirdResponse update(@PathVariable Long id, @Valid @RequestBody BirdRequest request) {
		return birdService.update(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Long id) {
		birdService.delete(id);
	}
}

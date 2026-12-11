package com.project.vdu.competition.controller;

import com.project.vdu.competition.dto.CompetitionResponse;
import com.project.vdu.competition.dto.CreateCompetitionRequest;
import com.project.vdu.competition.dto.UpdateCompetitionRequest;
import com.project.vdu.competition.service.CompetitionService;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/competitions")
public class CompetitionController {

	private final CompetitionService competitionService;

	public CompetitionController(CompetitionService competitionService) {
		this.competitionService = competitionService;
	}

	@PostMapping
	public ResponseEntity<CompetitionResponse> create(@Valid @RequestBody CreateCompetitionRequest request) {
		CompetitionResponse competition = competitionService.create(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(competition.id())
				.toUri();
		return ResponseEntity.created(location).body(competition);
	}

	@GetMapping
	public List<CompetitionResponse> findAll() {
		return competitionService.findAll();
	}

	@GetMapping("/{id}")
	public CompetitionResponse findById(@PathVariable Long id) {
		return competitionService.findById(id);
	}

	@PutMapping("/{id}")
	public CompetitionResponse update(
			@PathVariable Long id,
			@Valid @RequestBody UpdateCompetitionRequest request) {
		return competitionService.update(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Long id) {
		competitionService.delete(id);
	}
}

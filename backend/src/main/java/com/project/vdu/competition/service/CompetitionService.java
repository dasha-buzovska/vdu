package com.project.vdu.competition.service;

import com.project.vdu.competition.Competition;
import com.project.vdu.competition.CompetitionRepository;
import com.project.vdu.competition.CompetitionStatus;
import com.project.vdu.competition.dto.CompetitionResponse;
import com.project.vdu.competition.dto.CreateCompetitionRequest;
import com.project.vdu.competition.dto.UpdateCompetitionRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class CompetitionService {

	private final CompetitionRepository competitionRepository;

	public CompetitionService(CompetitionRepository competitionRepository) {
		this.competitionRepository = competitionRepository;
	}

	@Transactional
	public CompetitionResponse create(CreateCompetitionRequest request) {
		validateDateRange(request.startDate(), request.endDate());
		Competition competition = competitionRepository.save(
				new Competition(request.name(), request.startDate(), request.endDate()));
		return toResponse(competition);
	}

	@Transactional(readOnly = true)
	public List<CompetitionResponse> findAll() {
		return competitionRepository.findAllByOrderByStartDateAscIdAsc().stream()
				.map(CompetitionService::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public CompetitionResponse findById(Long id) {
		return toResponse(getCompetition(id));
	}

	@Transactional
	public CompetitionResponse update(Long id, UpdateCompetitionRequest request) {
		validateDateRange(request.startDate(), request.endDate());
		Competition competition = getCompetition(id);
		if (competition.getStatus() == CompetitionStatus.PUBLISHED && request.status() != null) {
			throw new InvalidCompetitionStatusTransitionException();
		}
		CompetitionStatus status = request.status() == null ? competition.getStatus() : request.status();
		competition.update(request.name(), request.startDate(), request.endDate(), status);
		return toResponse(competition);
	}

	@Transactional
	public void delete(Long id) {
		competitionRepository.delete(getCompetition(id));
	}

	private Competition getCompetition(Long id) {
		return competitionRepository.findById(id)
				.orElseThrow(CompetitionNotFoundException::new);
	}

	private static void validateDateRange(LocalDate startDate, LocalDate endDate) {
		if (endDate.isBefore(startDate)) {
			throw new InvalidCompetitionDateRangeException();
		}
	}

	private static CompetitionResponse toResponse(Competition competition) {
		return new CompetitionResponse(
				competition.getId(),
				competition.getName(),
				competition.getStartDate(),
				competition.getEndDate(),
				competition.getStatus());
	}
}

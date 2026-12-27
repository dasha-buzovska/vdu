package com.project.vdu.bird.count;

import com.project.vdu.bird.Bird;
import com.project.vdu.bird.BirdRepository;
import com.project.vdu.bird.count.dto.BirdCountItemRequest;
import com.project.vdu.bird.count.dto.BirdCountItemResponse;
import com.project.vdu.bird.count.dto.BirdCountRequest;
import com.project.vdu.bird.count.dto.BirdCountResponse;
import com.project.vdu.bird.service.BirdNotFoundException;
import com.project.vdu.team.TeamCompetition;
import com.project.vdu.team.service.TeamParticipationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class BirdCountService {

	private final TeamParticipationService teamParticipationService;
	private final BirdRepository birdRepository;
	private final BirdCountRepository birdCountRepository;

	public BirdCountService(
			TeamParticipationService teamParticipationService,
			BirdRepository birdRepository,
			BirdCountRepository birdCountRepository) {
		this.teamParticipationService = teamParticipationService;
		this.birdRepository = birdRepository;
		this.birdCountRepository = birdCountRepository;
	}

	@Transactional
	public BirdCountResponse add(String token, BirdCountRequest request) {
		TeamCompetition teamCompetition =
				teamParticipationService.resolveActiveTeamCompetitionForBirdCount(token, request.competitionId());
		if (!teamCompetition.getTeam().getId().equals(request.teamId())
				|| !teamCompetition.getCompetition().getId().equals(request.competitionId())) {
			throw new BirdCountContextMismatchException();
		}

		List<Bird> birds = request.birds().stream()
				.map(BirdCountItemRequest::birdId)
				.map(birdId -> birdRepository.findById(birdId)
						.orElseThrow(BirdNotFoundException::new))
				.toList();

		List<BirdCountItemResponse> results = new ArrayList<>(birds.size());
		for (int index = 0; index < birds.size(); index++) {
			Bird bird = birds.get(index);
			int quantity = request.birds().get(index).quantity();
			int updated = birdCountRepository.increment(
					teamCompetition.getId(), bird.getId(), quantity);
			if (updated == 0) {
				birdCountRepository.saveAndFlush(new BirdCount(teamCompetition, bird, quantity));
			}

			int totalCount = birdCountRepository
					.findByTeamCompetition_IdAndBird_Id(teamCompetition.getId(), bird.getId())
					.orElseThrow(IllegalStateException::new)
					.getCount();
			results.add(new BirdCountItemResponse(bird.getId(), quantity, totalCount));
		}
		return new BirdCountResponse(results);
	}
}

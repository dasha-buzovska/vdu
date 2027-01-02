package com.project.vdu.bird.count;

import com.project.vdu.bird.Bird;
import com.project.vdu.bird.BirdRepository;
import com.project.vdu.bird.count.dto.BirdCountItemRequest;
import com.project.vdu.bird.count.dto.BirdCountItemResponse;
import com.project.vdu.bird.count.dto.BirdCountDetailsResponse;
import com.project.vdu.bird.count.dto.BirdCountRequest;
import com.project.vdu.bird.count.dto.BirdCountResponse;
import com.project.vdu.bird.count.dto.TeamBirdCountSyncItemRequest;
import com.project.vdu.bird.count.dto.TeamBirdCountSyncRequest;
import com.project.vdu.bird.service.BirdNotFoundException;
import com.project.vdu.team.TeamCompetition;
import com.project.vdu.team.TeamCompetitionRepository;
import com.project.vdu.team.TeamMembershipRepository;
import com.project.vdu.team.service.TeamAccessDeniedException;
import com.project.vdu.team.service.TeamParticipationService;
import com.project.vdu.team.service.TeamCompetitionNotFoundException;
import com.project.vdu.user.User;
import com.project.vdu.user.UserRepository;
import com.project.vdu.user.UserRole;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

@Service
public class BirdCountService {

	private final TeamParticipationService teamParticipationService;
	private final BirdRepository birdRepository;
	private final BirdCountRepository birdCountRepository;
	private final TeamCompetitionRepository teamCompetitionRepository;
	private final TeamMembershipRepository teamMembershipRepository;
	private final UserRepository userRepository;

	public BirdCountService(
			TeamParticipationService teamParticipationService,
			BirdRepository birdRepository,
			BirdCountRepository birdCountRepository,
			TeamCompetitionRepository teamCompetitionRepository,
			TeamMembershipRepository teamMembershipRepository,
			UserRepository userRepository) {
		this.teamParticipationService = teamParticipationService;
		this.birdRepository = birdRepository;
		this.birdCountRepository = birdCountRepository;
		this.teamCompetitionRepository = teamCompetitionRepository;
		this.teamMembershipRepository = teamMembershipRepository;
		this.userRepository = userRepository;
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

	@Transactional
	public List<BirdCountDetailsResponse> synchronizeForTeam(
			Long teamId,
			Long competitionId,
			TeamBirdCountSyncRequest request,
			String userSubject) {
		if (!teamId.equals(request.teamId()) || !competitionId.equals(request.competitionId())) {
			throw new BirdCountContextMismatchException();
		}
		TeamCompetition participation = findAuthorizedTeamCompetition(teamId, competitionId, userSubject);
		List<Bird> birds = request.birds().stream()
				.map(TeamBirdCountSyncItemRequest::birdId)
				.map(birdId -> birdRepository.findById(birdId)
						.orElseThrow(BirdNotFoundException::new))
				.toList();
		List<BirdCount> existingCounts = birdCountRepository
				.findAllByTeamCompetition_IdOrderByBird_NameUk(participation.getId());
		HashMap<Long, BirdCount> existingByBirdId = new HashMap<>();
		for (BirdCount existing : existingCounts) {
			existingByBirdId.put(existing.getBird().getId(), existing);
		}

		List<BirdCountDetailsResponse> synchronizedCounts = new ArrayList<>(birds.size());
		for (int index = 0; index < birds.size(); index++) {
			Bird bird = birds.get(index);
			int count = request.birds().get(index).quantity();
			BirdCount existing = existingByBirdId.remove(bird.getId());
			if (existing == null) {
				birdCountRepository.saveAndFlush(new BirdCount(participation, bird, count));
			} else {
				existing.updateCount(count);
				birdCountRepository.saveAndFlush(existing);
			}
			synchronizedCounts.add(toDetails(bird, count));
		}
		for (BirdCount omitted : existingByBirdId.values()) {
			birdCountRepository.delete(omitted);
		}
		return synchronizedCounts;
	}

	private TeamCompetition findAuthorizedTeamCompetition(
			Long teamId,
			Long competitionId,
			String userSubject) {
		TeamCompetition participation = teamCompetitionRepository
				.findByTeam_IdAndCompetition_Id(teamId, competitionId)
				.orElseThrow(TeamCompetitionNotFoundException::new);
		User currentUser = findAuthenticatedUser(userSubject);
		boolean belongsToTeam = teamMembershipRepository.existsByTeam_IdAndUser_Id(
				teamId, currentUser.getId());
		if (currentUser.getRole() != UserRole.ADMIN && !belongsToTeam) {
			throw new TeamAccessDeniedException();
		}
		return participation;
	}

	private User findAuthenticatedUser(String userSubject) {
		try {
			long userId = Long.parseLong(userSubject);
			return userRepository.findById(userId)
					.orElseThrow(() -> new BadCredentialsException("Invalid authentication"));
		} catch (NumberFormatException | NullPointerException exception) {
			throw new BadCredentialsException("Invalid authentication");
		}
	}

	private static BirdCountDetailsResponse toDetails(Bird bird, int count) {
		return new BirdCountDetailsResponse(bird.getId(), bird.getNameUk(), bird.getNameLatin(), count);
	}
}

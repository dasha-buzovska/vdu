package com.project.vdu.team.service;

import com.project.vdu.competition.Competition;
import com.project.vdu.competition.CompetitionRepository;
import com.project.vdu.competition.CompetitionStatus;
import com.project.vdu.competition.service.CompetitionNotFoundException;
import com.project.vdu.competition.service.CompetitionNotOpenForTeamsException;
import com.project.vdu.region.Region;
import com.project.vdu.region.RegionRepository;
import com.project.vdu.region.service.RegionNotFoundException;
import com.project.vdu.team.Team;
import com.project.vdu.team.TeamCompetition;
import com.project.vdu.team.TeamCompetitionRepository;
import com.project.vdu.team.TeamMembership;
import com.project.vdu.team.TeamMembershipRepository;
import com.project.vdu.team.TeamMembershipRole;
import com.project.vdu.team.TeamRepository;
import com.project.vdu.team.dto.CompetitionAssociationResponse;
import com.project.vdu.team.dto.CreateTeamRequest;
import com.project.vdu.team.dto.TeamResponse;
import com.project.vdu.team.dto.UpdateTeamRequest;
import com.project.vdu.region.dto.RegionResponse;
import com.project.vdu.user.User;
import com.project.vdu.user.UserRepository;
import com.project.vdu.user.UserRole;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class TeamService {

	private final TeamRepository teamRepository;
	private final TeamMembershipRepository teamMembershipRepository;
	private final TeamCompetitionRepository teamCompetitionRepository;
	private final CompetitionRepository competitionRepository;
	private final RegionRepository regionRepository;
	private final UserRepository userRepository;

	public TeamService(
			TeamRepository teamRepository,
			TeamMembershipRepository teamMembershipRepository,
			TeamCompetitionRepository teamCompetitionRepository,
			CompetitionRepository competitionRepository,
			RegionRepository regionRepository,
			UserRepository userRepository) {
		this.teamRepository = teamRepository;
		this.teamMembershipRepository = teamMembershipRepository;
		this.teamCompetitionRepository = teamCompetitionRepository;
		this.competitionRepository = competitionRepository;
		this.regionRepository = regionRepository;
		this.userRepository = userRepository;
	}

	@Transactional
	public TeamResponse create(Long competitionId, CreateTeamRequest request, String userSubject) {
		Competition competition = competitionRepository.findById(competitionId)
				.orElseThrow(CompetitionNotFoundException::new);
		if (competition.getStatus() != CompetitionStatus.PUBLISHED) {
			throw new CompetitionNotOpenForTeamsException();
		}
		Region region = regionRepository.findById(request.regionId())
				.orElseThrow(RegionNotFoundException::new);
		User captain = findAuthenticatedUser(userSubject);

		Team team = teamRepository.saveAndFlush(new Team(request.name(), region));
		teamMembershipRepository.saveAndFlush(
				new TeamMembership(team, captain, TeamMembershipRole.CAPTAIN));
		teamCompetitionRepository.saveAndFlush(new TeamCompetition(team, competition));

		return toResponse(team);
	}

	@Transactional
	public TeamResponse update(Long teamId, UpdateTeamRequest request, String userSubject) {
		Team team = findTeam(teamId);
		User currentUser = findAuthenticatedUser(userSubject);
		boolean isCaptain = teamMembershipRepository.existsByTeam_IdAndUser_IdAndRole(
				teamId, currentUser.getId(), TeamMembershipRole.CAPTAIN);
		if (currentUser.getRole() != UserRole.ADMIN && !isCaptain) {
			throw new TeamAccessDeniedException();
		}

		Region region = request.regionId() == null
				? team.getRegion()
				: regionRepository.findById(request.regionId()).orElseThrow(RegionNotFoundException::new);
		team.update(request.name(), region);
		teamRepository.saveAndFlush(team);
		return toResponse(team);
	}

	@Transactional(readOnly = true)
	public TeamResponse findById(Long teamId) {
		return toResponse(findTeam(teamId));
	}

	private Team findTeam(Long teamId) {
		return teamRepository.findWithRegionById(teamId)
				.orElseThrow(TeamNotFoundException::new);
	}

	private TeamResponse toResponse(Team team) {
		List<TeamCompetition> participations = teamCompetitionRepository.findAllByTeam_Id(team.getId());
		List<CompetitionAssociationResponse> competitions = participations.stream()
				.sorted(Comparator
						.comparing((TeamCompetition participation) ->
								participation.getCompetition().getStartDate())
						.thenComparing(participation -> participation.getCompetition().getId()))
				.map(participation -> new CompetitionAssociationResponse(
						participation.getCompetition().getId(),
						participation.getCompetition().getName()))
				.toList();
		TeamMembership captainMembership = teamMembershipRepository
				.findFirstByTeam_IdAndRoleOrderByIdAsc(team.getId(), TeamMembershipRole.CAPTAIN)
				.orElse(null);
		Region region = team.getRegion();

		return new TeamResponse(
				team.getId(),
				team.getName(),
				team.getCreatedAt(),
				competitions.isEmpty() ? null : competitions.getFirst().id(),
				captainMembership == null ? null : captainMembership.getUser().getId(),
				captainMembership == null ? null : captainMembership.getRole(),
				region == null ? null : new RegionResponse(region.getId(), region.getName()),
				competitions);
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
}

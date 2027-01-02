package com.project.vdu.team.service;

import com.project.vdu.bird.count.BirdCountRepository;
import com.project.vdu.bird.count.dto.BirdCountDetailsResponse;
import com.project.vdu.competition.Competition;
import com.project.vdu.competition.CompetitionParticipationStatus;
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
import com.project.vdu.team.TeamRepository;
import com.project.vdu.team.dto.CompetitionAssociationResponse;
import com.project.vdu.team.dto.CreateTeamRequest;
import com.project.vdu.team.dto.MyTeamResponse;
import com.project.vdu.region.dto.RegionResponse;
import com.project.vdu.team.dto.TeamResponse;
import com.project.vdu.team.dto.UpdateTeamRequest;
import com.project.vdu.user.User;
import com.project.vdu.user.UserRepository;
import com.project.vdu.user.UserRole;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class TeamService {

	private final TeamRepository teamRepository;
	private final TeamMembershipRepository teamMembershipRepository;
	private final TeamCompetitionRepository teamCompetitionRepository;
	private final CompetitionRepository competitionRepository;
	private final RegionRepository regionRepository;
	private final UserRepository userRepository;
	private final BirdCountRepository birdCountRepository;

	public TeamService(
			TeamRepository teamRepository,
			TeamMembershipRepository teamMembershipRepository,
			TeamCompetitionRepository teamCompetitionRepository,
			CompetitionRepository competitionRepository,
			RegionRepository regionRepository,
			UserRepository userRepository,
			BirdCountRepository birdCountRepository) {
		this.teamRepository = teamRepository;
		this.teamMembershipRepository = teamMembershipRepository;
		this.teamCompetitionRepository = teamCompetitionRepository;
		this.competitionRepository = competitionRepository;
		this.regionRepository = regionRepository;
		this.userRepository = userRepository;
		this.birdCountRepository = birdCountRepository;
	}

	@Transactional
	public TeamResponse create(Long competitionId, CreateTeamRequest request, String userSubject) {
		Competition competition = competitionRepository.findByIdForUpdate(competitionId)
				.orElseThrow(CompetitionNotFoundException::new);
		if (competition.getStatus() != CompetitionStatus.PUBLISHED) {
			throw new CompetitionNotOpenForTeamsException();
		}
		User captain = findAuthenticatedUser(userSubject);
		if (!teamMembershipRepository.findAllByUserIdAndCompetitionId(captain.getId(), competitionId).isEmpty()) {
			throw new UserAlreadyInCompetitionException();
		}
		Region region = regionRepository.findById(request.regionId())
				.orElseThrow(RegionNotFoundException::new);
		String name = request.name().trim();
		if (teamRepository.existsByNameIgnoreCase(name)) {
			throw new TeamNameAlreadyExistsException();
		}

		Team team = saveTeam(new Team(name, region));
		teamMembershipRepository.saveAndFlush(
				new TeamMembership(team, captain));
		teamCompetitionRepository.saveAndFlush(new TeamCompetition(team, competition));

		return toResponse(team);
	}

	@Transactional
	public TeamResponse update(Long teamId, UpdateTeamRequest request, String userSubject) {
		Team team = findTeam(teamId);
		User currentUser = findAuthenticatedUser(userSubject);
		boolean belongsToTeam = teamMembershipRepository.existsByTeam_IdAndUser_Id(
				teamId, currentUser.getId());
		if (currentUser.getRole() != UserRole.ADMIN && !belongsToTeam) {
			throw new TeamAccessDeniedException();
		}

		Region region = request.regionId() == null
				? team.getRegion()
				: regionRepository.findById(request.regionId()).orElseThrow(RegionNotFoundException::new);
		String name = request.name().trim();
		if (!team.getName().equalsIgnoreCase(name)
				&& teamRepository.existsByNameIgnoreCaseAndIdNot(name, teamId)) {
			throw new TeamNameAlreadyExistsException();
		}
		team.update(name, region);
		saveTeam(team);
		return toResponse(team);
	}

	private Team saveTeam(Team team) {
		try {
			return teamRepository.saveAndFlush(team);
		} catch (DataIntegrityViolationException exception) {
			if (isTeamNameUniqueViolation(exception)) {
				throw new TeamNameAlreadyExistsException();
			}
			throw exception;
		}
	}

	private boolean isTeamNameUniqueViolation(Throwable exception) {
		Throwable cause = exception;
		while (cause != null) {
			if (cause instanceof ConstraintViolationException violation
					&& violation.getConstraintName() != null
					&& violation.getConstraintName().toLowerCase(Locale.ROOT)
							.contains("uk_teams_name_lower")) {
				return true;
			}
			cause = cause.getCause();
		}
		return false;
	}

	@Transactional(readOnly = true)
	public TeamResponse findById(Long teamId) {
		return toResponse(findTeam(teamId));
	}

	@Transactional(readOnly = true)
	public MyTeamResponse findMyTeam(Long competitionId, String userSubject) {
		Competition competition = competitionRepository.findById(competitionId)
				.orElseThrow(CompetitionNotFoundException::new);
		User currentUser = findAuthenticatedUser(userSubject);
		boolean competitionStarted = CompetitionParticipationStatus.fromDates(
				competition.getStartDate(),
				competition.getEndDate(),
				LocalDate.now(ZoneOffset.UTC)) != CompetitionParticipationStatus.NOT_STARTED;
		return teamMembershipRepository
				.findAllByUserIdAndCompetitionId(currentUser.getId(), competitionId)
				.stream()
				.findFirst()
				.map(membership -> {
					Team team = membership.getTeam();
					List<BirdCountDetailsResponse> birdCounts = competitionStarted
							? birdCountRepository
									.findAllByTeamCompetition_IdOrderByBird_NameUk(
											teamCompetitionRepository
													.findIdByTeamAndCompetition(team.getId(), competitionId)
													.orElseThrow(TeamCompetitionNotFoundException::new))
									.stream()
									.map(birdCount -> new BirdCountDetailsResponse(
											birdCount.getBird().getId(),
											birdCount.getBird().getNameUk(),
											birdCount.getBird().getNameLatin(),
											birdCount.getCount()))
									.toList()
							: List.of();
					return new MyTeamResponse(
							team.getId(),
							team.getName(),
							team.getRegion() == null
									? null
									: new RegionResponse(team.getRegion().getId(), team.getRegion().getName()),
							currentUser.getRole(),
							birdCounts);
				})
				.orElse(null);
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
				.findFirstByTeam_IdOrderByIdAsc(team.getId())
				.orElse(null);
		Region region = team.getRegion();

		return new TeamResponse(
				team.getId(),
				team.getName(),
				team.getCreatedAt(),
				competitions.isEmpty() ? null : competitions.getFirst().id(),
				captainMembership == null ? null : captainMembership.getUser().getId(),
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

package com.project.vdu.team.service;

import com.project.vdu.competition.Competition;
import com.project.vdu.competition.CompetitionRepository;
import com.project.vdu.competition.service.CompetitionNotFoundException;
import com.project.vdu.team.Team;
import com.project.vdu.team.TeamCompetition;
import com.project.vdu.team.TeamCompetitionRepository;
import com.project.vdu.team.TeamMembership;
import com.project.vdu.team.TeamMembershipRepository;
import com.project.vdu.team.TeamMembershipRole;
import com.project.vdu.team.TeamRepository;
import com.project.vdu.team.dto.TeamResponse;
import com.project.vdu.user.User;
import com.project.vdu.user.UserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeamService {

	private final TeamRepository teamRepository;
	private final TeamMembershipRepository teamMembershipRepository;
	private final TeamCompetitionRepository teamCompetitionRepository;
	private final CompetitionRepository competitionRepository;
	private final UserRepository userRepository;

	public TeamService(
			TeamRepository teamRepository,
			TeamMembershipRepository teamMembershipRepository,
			TeamCompetitionRepository teamCompetitionRepository,
			CompetitionRepository competitionRepository,
			UserRepository userRepository) {
		this.teamRepository = teamRepository;
		this.teamMembershipRepository = teamMembershipRepository;
		this.teamCompetitionRepository = teamCompetitionRepository;
		this.competitionRepository = competitionRepository;
		this.userRepository = userRepository;
	}

	@Transactional
	public TeamResponse create(Long competitionId, String name, String userSubject) {
		Competition competition = competitionRepository.findById(competitionId)
				.orElseThrow(CompetitionNotFoundException::new);
		User captain = findAuthenticatedUser(userSubject);

		Team team = teamRepository.saveAndFlush(new Team(name));
		teamMembershipRepository.saveAndFlush(
				new TeamMembership(team, captain, TeamMembershipRole.CAPTAIN));
		teamCompetitionRepository.saveAndFlush(new TeamCompetition(team, competition));

		return new TeamResponse(
				team.getId(),
				team.getName(),
				team.getCreatedAt(),
				competition.getId(),
				captain.getId(),
				TeamMembershipRole.CAPTAIN);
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

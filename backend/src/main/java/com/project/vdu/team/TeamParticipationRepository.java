package com.project.vdu.team;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TeamParticipationRepository extends JpaRepository<TeamParticipation, Long> {

	Optional<TeamParticipation> findByTeamCompetition_Id(Long teamCompetitionId);

	@EntityGraph(attributePaths = {
			"teamCompetition.team",
			"teamCompetition.competition"
	})
	Optional<TeamParticipation> findWithTeamCompetitionByTokenHash(String tokenHash);
}

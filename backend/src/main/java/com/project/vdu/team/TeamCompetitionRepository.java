package com.project.vdu.team;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

@Repository
public interface TeamCompetitionRepository extends JpaRepository<TeamCompetition, Long> {

	List<TeamCompetition> findAllByTeam_Id(Long teamId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<TeamCompetition> findByTeam_IdAndCompetition_Id(Long teamId, Long competitionId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select teamCompetition from TeamCompetition teamCompetition where teamCompetition.id = :id")
	Optional<TeamCompetition> findByIdForUpdate(@Param("id") Long id);

	@Query("""
			select teamCompetition.id
			from TeamCompetition teamCompetition
			where teamCompetition.team.id = :teamId
				and teamCompetition.competition.id = :competitionId
			""")
	Optional<Long> findIdByTeamAndCompetition(
			@Param("teamId") Long teamId,
			@Param("competitionId") Long competitionId);
}

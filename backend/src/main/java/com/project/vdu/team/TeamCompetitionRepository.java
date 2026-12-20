package com.project.vdu.team;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

@Repository
public interface TeamCompetitionRepository extends JpaRepository<TeamCompetition, Long> {

	List<TeamCompetition> findAllByTeam_Id(Long teamId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<TeamCompetition> findByTeam_IdAndCompetition_Id(Long teamId, Long competitionId);
}

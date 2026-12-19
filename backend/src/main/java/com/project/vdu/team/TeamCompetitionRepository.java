package com.project.vdu.team;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TeamCompetitionRepository extends JpaRepository<TeamCompetition, Long> {

	List<TeamCompetition> findAllByTeam_Id(Long teamId);
}

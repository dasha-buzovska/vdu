package com.project.vdu.team;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TeamCompetitionRepository extends JpaRepository<TeamCompetition, Long> {
}

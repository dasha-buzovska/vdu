package com.project.vdu.competition;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

@Repository
public interface CompetitionRepository extends JpaRepository<Competition, Long> {

	List<Competition> findAllByOrderByStartDateAscIdAsc();

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select competition from Competition competition where competition.id = :id")
	Optional<Competition> findByIdForUpdate(@Param("id") Long id);
}

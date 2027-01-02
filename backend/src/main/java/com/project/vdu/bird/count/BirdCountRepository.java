package com.project.vdu.bird.count;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BirdCountRepository extends JpaRepository<BirdCount, Long> {

	@Modifying
	@Query("""
			update BirdCount birdCount
			set birdCount.count = birdCount.count + :quantity
			where birdCount.teamCompetition.id = :teamCompetitionId
				and birdCount.bird.id = :birdId
			""")
	int increment(
			@Param("teamCompetitionId") Long teamCompetitionId,
			@Param("birdId") Long birdId,
			@Param("quantity") int quantity);

	Optional<BirdCount> findByTeamCompetition_IdAndBird_Id(Long teamCompetitionId, Long birdId);

	@EntityGraph(attributePaths = "bird")
	List<BirdCount> findAllByTeamCompetition_IdOrderByBird_NameUk(Long teamCompetitionId);
}

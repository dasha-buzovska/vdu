package com.project.vdu.bird.rarity;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BirdRarityRepository extends JpaRepository<BirdRarity, Long> {

	@EntityGraph(attributePaths = "region")
	List<BirdRarity> findAllByBird_Id(Long birdId);

	boolean existsByBird_IdAndStatus(Long birdId, BirdRarityStatus status);

	boolean existsByBird_IdAndStatusAndIdNot(Long birdId, BirdRarityStatus status, Long id);

	boolean existsByBird_IdAndRegion_IdAndSeason(Long birdId, Long regionId, BirdSeason season);

	boolean existsByBird_IdAndRegion_IdAndSeasonAndIdNot(
			Long birdId, Long regionId, BirdSeason season, Long id);

	@EntityGraph(attributePaths = "region")
	Optional<BirdRarity> findByIdAndBird_Id(Long id, Long birdId);
}

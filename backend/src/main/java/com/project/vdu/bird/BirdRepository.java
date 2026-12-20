package com.project.vdu.bird;

import com.project.vdu.bird.rarity.dto.BirdCatalogResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BirdRepository extends JpaRepository<Bird, Long> {

	boolean existsByNameUk(String nameUk);

	boolean existsByNameUkAndIdNot(String nameUk, Long id);

	boolean existsByNormalizedLatinName(String normalizedLatinName);

	boolean existsByNormalizedLatinNameAndIdNot(String normalizedLatinName, Long id);

	@Query(value = """
			SELECT * FROM birds
			WHERE name_uk_normalized LIKE :prefix ESCAPE '!'
			""", nativeQuery = true)
	List<Bird> findByUkrainianNamePrefix(@Param("prefix") String prefix);

	@Query("""
			select new com.project.vdu.bird.rarity.dto.BirdCatalogResponse(
				b.id,
				b.nameUk,
				b.nameLatin,
				case
					when exists (
						select rare.id from BirdRarity rare
						where rare.bird = b and rare.status = com.project.vdu.bird.rarity.BirdRarityStatus.RARE
					) then 'RARE'
					when exists (
						select uncommon.id from BirdRarity uncommon
						where uncommon.bird = b
							and uncommon.status = com.project.vdu.bird.rarity.BirdRarityStatus.UNCOMMON
					) then 'UNCOMMON'
					else 'COMMON'
				end
			)
			from Bird b
			where (:prefix is null or b.normalizedUkrainianName like :prefix escape '!')
			""")
	List<BirdCatalogResponse> findCatalog(@Param("prefix") String prefix);
}

package com.project.vdu.bird;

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
}

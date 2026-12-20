package com.project.vdu.bird.service;

import com.project.vdu.bird.Bird;
import com.project.vdu.bird.BirdRepository;
import com.project.vdu.bird.dto.BirdRequest;
import com.project.vdu.bird.dto.BirdResponse;
import com.project.vdu.bird.rarity.dto.BirdCatalogResponse;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Collator;
import java.util.List;
import java.util.Locale;

@Service
public class BirdService {

	private final BirdRepository birdRepository;

	public BirdService(BirdRepository birdRepository) {
		this.birdRepository = birdRepository;
	}

	@Transactional(readOnly = true)
	public List<BirdResponse> findAll(String search) {
		Collator ukrainianCollator = Collator.getInstance(Locale.forLanguageTag("uk"));
		String trimmedSearch = search == null ? "" : search.trim();
		List<Bird> birds;
		if (trimmedSearch.isEmpty()) {
			birds = birdRepository.findAll();
		} else {
			String escapedSearch = trimmedSearch
					.replace("!", "!!")
					.replace("%", "!%")
					.replace("_", "!_")
					.toLowerCase(Locale.ROOT) + "%";
			birds = birdRepository.findByUkrainianNamePrefix(escapedSearch);
		}
		return birds.stream()
				.sorted((first, second) -> ukrainianCollator.compare(first.getNameUk(), second.getNameUk()))
				.map(BirdService::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<BirdCatalogResponse> findBirdsWithRarityStatus(String search) {
		String trimmedSearch = search == null ? "" : search.trim();
		String prefix = trimmedSearch.isEmpty() ? null : toPrefixPattern(trimmedSearch);
		Collator ukrainianCollator = Collator.getInstance(Locale.forLanguageTag("uk"));
		return birdRepository.findCatalog(prefix).stream()
				.sorted((first, second) -> ukrainianCollator.compare(first.nameUk(), second.nameUk()))
				.toList();
	}

	@Transactional
	public BirdResponse create(BirdRequest request) {
		String nameUk = request.nameUk().trim();
		String nameLatin = request.nameLatin().trim();
		if (birdRepository.existsByNameUk(nameUk)
				|| birdRepository.existsByNormalizedLatinName(normalize(nameLatin))) {
			throw new BirdNameAlreadyExistsException();
		}

		return toResponse(save(new Bird(nameUk, nameLatin)));
	}

	@Transactional
	public BirdResponse update(Long id, BirdRequest request) {
		Bird bird = getBird(id);
		String nameUk = request.nameUk().trim();
		String nameLatin = request.nameLatin().trim();
		if (birdRepository.existsByNameUkAndIdNot(nameUk, id)
				|| birdRepository.existsByNormalizedLatinNameAndIdNot(normalize(nameLatin), id)) {
			throw new BirdNameAlreadyExistsException();
		}

		bird.update(nameUk, nameLatin);
		return toResponse(save(bird));
	}

	@Transactional
	public void delete(Long id) {
		Bird bird = getBird(id);
		try {
			birdRepository.delete(bird);
			birdRepository.flush();
		} catch (DataIntegrityViolationException exception) {
			throw new BirdReferencedException();
		}
	}

	private Bird save(Bird bird) {
		try {
			return birdRepository.saveAndFlush(bird);
		} catch (DataIntegrityViolationException exception) {
			if (isBirdNameUniqueViolation(exception)) {
				throw new BirdNameAlreadyExistsException();
			}
			throw exception;
		}
	}

	private boolean isBirdNameUniqueViolation(Throwable exception) {
		Throwable cause = exception;
		while (cause != null) {
			if (cause instanceof ConstraintViolationException violation
					&& violation.getConstraintName() != null
					&& (violation.getConstraintName().toLowerCase(Locale.ROOT).contains("uk_birds_name_uk")
					|| violation.getConstraintName().toLowerCase(Locale.ROOT)
							.contains("uk_birds_name_latin_lower"))) {
				return true;
			}
			cause = cause.getCause();
		}
		return false;
	}

	private Bird getBird(Long id) {
		return birdRepository.findById(id).orElseThrow(BirdNotFoundException::new);
	}

	private static String normalize(String name) {
		return name.toLowerCase(Locale.ROOT);
	}

	private static String toPrefixPattern(String search) {
		return search.replace("!", "!!")
				.replace("%", "!%")
				.replace("_", "!_")
				.toLowerCase(Locale.ROOT) + "%";
	}

	private static BirdResponse toResponse(Bird bird) {
		return new BirdResponse(bird.getId(), bird.getNameUk(), bird.getNameLatin());
	}
}

package com.project.vdu.bird.rarity.service;

import com.project.vdu.bird.Bird;
import com.project.vdu.bird.BirdRepository;
import com.project.vdu.bird.rarity.BirdRarity;
import com.project.vdu.bird.rarity.BirdRarityRepository;
import com.project.vdu.bird.rarity.BirdRarityStatus;
import com.project.vdu.bird.rarity.dto.BirdRarityRequest;
import com.project.vdu.bird.rarity.dto.BirdRarityResponse;
import com.project.vdu.region.Region;
import com.project.vdu.region.RegionRepository;
import com.project.vdu.region.service.RegionNotFoundException;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class BirdRarityService {

	private final BirdRepository birdRepository;
	private final BirdRarityRepository birdRarityRepository;
	private final RegionRepository regionRepository;

	public BirdRarityService(
			BirdRepository birdRepository,
			BirdRarityRepository birdRarityRepository,
			RegionRepository regionRepository) {
		this.birdRepository = birdRepository;
		this.birdRarityRepository = birdRarityRepository;
		this.regionRepository = regionRepository;
	}

	@Transactional(readOnly = true)
	public List<BirdRarityResponse> findAll(Long birdId) {
		getBird(birdId);
		return birdRarityRepository.findAllByBird_Id(birdId).stream()
				.sorted(Comparator
						.comparing(BirdRarity::getStatus)
						.thenComparing(rarity -> rarity.getRegion() == null ? "" : rarity.getRegion().getName())
						.thenComparing(rarity -> rarity.getSeason() == null ? "" : rarity.getSeason().name()))
				.map(BirdRarityService::toResponse)
				.toList();
	}

	@Transactional
	public BirdRarityResponse create(Long birdId, BirdRarityRequest request) {
		Bird bird = getBird(birdId);
		Region region = validateAndGetRegion(request);
		if (request.status() == BirdRarityStatus.RARE
				? birdRarityRepository.existsByBird_IdAndStatus(birdId, BirdRarityStatus.RARE)
				: birdRarityRepository.existsByBird_IdAndRegion_IdAndSeason(
						birdId, region.getId(), request.season())) {
			throw new BirdRarityAlreadyExistsException();
		}

		return toResponse(save(new BirdRarity(bird, request.status(), region, request.season())));
	}

	@Transactional
	public BirdRarityResponse update(Long birdId, Long rarityId, BirdRarityRequest request) {
		getBird(birdId);
		BirdRarity rarity = birdRarityRepository.findByIdAndBird_Id(rarityId, birdId)
				.orElseThrow(BirdRarityNotFoundException::new);
		Region region = validateAndGetRegion(request);
		boolean duplicate = request.status() == BirdRarityStatus.RARE
				? birdRarityRepository.existsByBird_IdAndStatusAndIdNot(
						birdId, BirdRarityStatus.RARE, rarityId)
				: birdRarityRepository.existsByBird_IdAndRegion_IdAndSeasonAndIdNot(
						birdId, region.getId(), request.season(), rarityId);
		if (duplicate) {
			throw new BirdRarityAlreadyExistsException();
		}

		rarity.update(request.status(), region, request.season());
		return toResponse(save(rarity));
	}

	@Transactional
	public void delete(Long birdId, Long rarityId) {
		getBird(birdId);
		BirdRarity rarity = birdRarityRepository.findByIdAndBird_Id(rarityId, birdId)
				.orElseThrow(BirdRarityNotFoundException::new);
		birdRarityRepository.delete(rarity);
	}

	private Region validateAndGetRegion(BirdRarityRequest request) {
		if (request.status() == BirdRarityStatus.RARE) {
			if (request.regionId() != null || request.season() != null) {
				throw new InvalidBirdRarityException();
			}
			return null;
		}
		if (request.regionId() == null || request.season() == null) {
			throw new InvalidBirdRarityException();
		}
		return regionRepository.findById(request.regionId())
				.orElseThrow(RegionNotFoundException::new);
	}

	private BirdRarity save(BirdRarity rarity) {
		try {
			return birdRarityRepository.saveAndFlush(rarity);
		} catch (DataIntegrityViolationException exception) {
			if (isRarityUniqueViolation(exception)) {
				throw new BirdRarityAlreadyExistsException();
			}
			throw exception;
		}
	}

	private boolean isRarityUniqueViolation(Throwable exception) {
		Throwable cause = exception;
		while (cause != null) {
			if (cause instanceof ConstraintViolationException violation
					&& violation.getConstraintName() != null
					&& (violation.getConstraintName().toLowerCase(Locale.ROOT)
							.contains("uq_bird_rarities_one_rare_per_bird")
					|| violation.getConstraintName().toLowerCase(Locale.ROOT)
							.contains("uq_bird_rarities_bird_region_season"))) {
				return true;
			}
			cause = cause.getCause();
		}
		return false;
	}

	private Bird getBird(Long birdId) {
		return birdRepository.findById(birdId).orElseThrow(
				com.project.vdu.bird.service.BirdNotFoundException::new);
	}

	private static BirdRarityResponse toResponse(BirdRarity rarity) {
		Region region = rarity.getRegion();
		return new BirdRarityResponse(
				rarity.getId(),
				rarity.getBird().getId(),
				rarity.getStatus(),
				region == null ? null : region.getId(),
				region == null ? null : region.getName(),
				rarity.getSeason());
	}
}

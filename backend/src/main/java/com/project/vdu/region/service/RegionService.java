package com.project.vdu.region.service;

import com.project.vdu.region.RegionRepository;
import com.project.vdu.region.dto.RegionResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class RegionService {

	private final RegionRepository regionRepository;

	public RegionService(RegionRepository regionRepository) {
		this.regionRepository = regionRepository;
	}

	@Transactional(readOnly = true)
	public List<RegionResponse> findAll() {
		Collator ukrainianCollator = Collator.getInstance(Locale.forLanguageTag("uk"));
		return regionRepository.findAll().stream()
				.sorted(Comparator.comparing(region -> region.getName(), ukrainianCollator))
				.map(region -> new RegionResponse(region.getId(), region.getName()))
				.toList();
	}
}

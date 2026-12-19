package com.project.vdu.region.controller;

import com.project.vdu.region.dto.RegionResponse;
import com.project.vdu.region.service.RegionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/regions")
public class RegionController {

	private final RegionService regionService;

	public RegionController(RegionService regionService) {
		this.regionService = regionService;
	}

	@GetMapping
	public List<RegionResponse> findAll() {
		return regionService.findAll();
	}
}

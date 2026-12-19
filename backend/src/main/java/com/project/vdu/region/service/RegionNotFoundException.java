package com.project.vdu.region.service;

public class RegionNotFoundException extends RuntimeException {

	public RegionNotFoundException() {
		super("Region not found");
	}
}

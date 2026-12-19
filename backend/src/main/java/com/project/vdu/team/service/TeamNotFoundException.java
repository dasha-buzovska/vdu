package com.project.vdu.team.service;

public class TeamNotFoundException extends RuntimeException {

	public TeamNotFoundException() {
		super("Team not found");
	}
}

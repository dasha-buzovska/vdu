package com.project.vdu.team.service;

public class TeamNameAlreadyExistsException extends RuntimeException {

	public TeamNameAlreadyExistsException() {
		super("Team name is already taken");
	}
}

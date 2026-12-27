package com.project.vdu.team.service;

public class BirdCountCompetitionNotInProgressException extends RuntimeException {

	public BirdCountCompetitionNotInProgressException() {
		super("Bird counts can only be submitted while the competition is in progress");
	}
}

package com.project.vdu.competition.service;

public class CompetitionNotOpenForTeamsException extends RuntimeException {

	public CompetitionNotOpenForTeamsException() {
		super("Competition is not open for team creation");
	}
}

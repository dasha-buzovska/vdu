package com.project.vdu.team.service;

public class TeamCompetitionNotFoundException extends RuntimeException {

	public TeamCompetitionNotFoundException() {
		super("Team does not participate in this competition");
	}
}

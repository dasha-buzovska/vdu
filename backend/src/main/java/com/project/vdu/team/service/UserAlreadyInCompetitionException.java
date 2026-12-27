package com.project.vdu.team.service;

public class UserAlreadyInCompetitionException extends RuntimeException {

	public UserAlreadyInCompetitionException() {
		super("User already belongs to a team in this competition");
	}
}

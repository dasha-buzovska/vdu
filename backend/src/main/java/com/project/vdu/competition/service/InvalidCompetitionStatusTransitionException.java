package com.project.vdu.competition.service;

public class InvalidCompetitionStatusTransitionException extends RuntimeException {

	public InvalidCompetitionStatusTransitionException() {
		super("A published competition cannot be published again or returned to draft");
	}
}

package com.project.vdu.team.service;

public class TeamInvitationAlreadyActiveException extends RuntimeException {

	public TeamInvitationAlreadyActiveException() {
		super("A valid invitation already exists for this team and competition");
	}
}

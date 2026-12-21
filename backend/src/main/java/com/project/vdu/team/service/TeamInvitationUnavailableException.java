package com.project.vdu.team.service;

public class TeamInvitationUnavailableException extends RuntimeException {

	public TeamInvitationUnavailableException() {
		super("Invitations are available only during a published competition");
	}
}

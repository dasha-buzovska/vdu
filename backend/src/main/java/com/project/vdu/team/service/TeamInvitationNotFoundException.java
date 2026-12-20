package com.project.vdu.team.service;

public class TeamInvitationNotFoundException extends RuntimeException {

	public TeamInvitationNotFoundException() {
		super("Invitation not found");
	}
}

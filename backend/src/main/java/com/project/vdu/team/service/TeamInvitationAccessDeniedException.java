package com.project.vdu.team.service;

public class TeamInvitationAccessDeniedException extends RuntimeException {

	public TeamInvitationAccessDeniedException() {
		super("Only the team captain or an administrator can create an invitation");
	}
}

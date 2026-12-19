package com.project.vdu.team.service;

public class TeamAccessDeniedException extends RuntimeException {

	public TeamAccessDeniedException() {
		super("Only the team captain or an administrator can edit this team");
	}
}

package com.project.vdu.team;

import com.project.vdu.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "team_memberships", uniqueConstraints = {
		@UniqueConstraint(name = "uk_team_memberships_team_user", columnNames = {"team_id", "user_id"})
})
public class TeamMembership {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "team_id", nullable = false)
	private Team team;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Enumerated(EnumType.STRING)
	@Column(name = "membership_role", nullable = false, length = 20)
	private TeamMembershipRole role;

	protected TeamMembership() {
	}

	public TeamMembership(Team team, User user, TeamMembershipRole role) {
		this.team = team;
		this.user = user;
		this.role = role;
	}

	public Long getId() {
		return id;
	}

	public Team getTeam() {
		return team;
	}

	public User getUser() {
		return user;
	}

	public TeamMembershipRole getRole() {
		return role;
	}
}

package com.project.vdu.team;

import com.project.vdu.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "team_participation", uniqueConstraints = {
		@UniqueConstraint(name = "uk_team_participation_team_competition", columnNames = "team_competition_id"),
		@UniqueConstraint(name = "uk_team_participation_token_hash", columnNames = "token_hash")
})
public class TeamParticipation {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "team_competition_id", nullable = false)
	private TeamCompetition teamCompetition;

	@Column(name = "token_hash", nullable = false, length = 64)
	private String tokenHash;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "created_by", nullable = false)
	private User createdBy;

	protected TeamParticipation() {
	}

	public TeamParticipation(
			TeamCompetition teamCompetition,
			String tokenHash,
			Instant createdAt,
			Instant expiresAt,
			User createdBy) {
		this.teamCompetition = teamCompetition;
		this.tokenHash = tokenHash;
		this.createdAt = createdAt;
		this.expiresAt = expiresAt;
		this.createdBy = createdBy;
	}

	public void replace(
			String tokenHash,
			Instant createdAt,
			Instant expiresAt,
			User createdBy) {
		this.tokenHash = tokenHash;
		this.createdAt = createdAt;
		this.expiresAt = expiresAt;
		this.createdBy = createdBy;
	}

	public Long getId() {
		return id;
	}

	public TeamCompetition getTeamCompetition() {
		return teamCompetition;
	}

	public String getTokenHash() {
		return tokenHash;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}

	public User getCreatedBy() {
		return createdBy;
	}

}

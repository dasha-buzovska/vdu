package com.project.vdu.team;

import com.project.vdu.competition.Competition;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "team_competition", uniqueConstraints = {
		@UniqueConstraint(name = "uk_team_competition_team_competition", columnNames = {"team_id", "competition_id"})
})
public class TeamCompetition {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "team_id", nullable = false)
	private Team team;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "competition_id", nullable = false)
	private Competition competition;

	protected TeamCompetition() {
	}

	public TeamCompetition(Team team, Competition competition) {
		this.team = team;
		this.competition = competition;
	}

	public Long getId() {
		return id;
	}

	public Team getTeam() {
		return team;
	}

	public Competition getCompetition() {
		return competition;
	}
}

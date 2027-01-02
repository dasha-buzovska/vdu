package com.project.vdu.bird.count;

import com.project.vdu.bird.Bird;
import com.project.vdu.team.TeamCompetition;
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

@Entity
@Table(name = "bird_counts", uniqueConstraints = {
		@UniqueConstraint(
				name = "uk_bird_counts_team_competition_bird",
				columnNames = {"team_competition_id", "bird_id"})
})
public class BirdCount {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "team_competition_id", nullable = false)
	private TeamCompetition teamCompetition;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "bird_id", nullable = false)
	private Bird bird;

	@Column(name = "count", nullable = false)
	private int count;

	protected BirdCount() {
	}

	public BirdCount(TeamCompetition teamCompetition, Bird bird, int count) {
		this.teamCompetition = teamCompetition;
		this.bird = bird;
		this.count = count;
	}

	public Long getId() {
		return id;
	}

	public TeamCompetition getTeamCompetition() {
		return teamCompetition;
	}

	public Bird getBird() {
		return bird;
	}

	public int getCount() {
		return count;
	}

	public void updateCount(int count) {
		this.count = count;
	}
}

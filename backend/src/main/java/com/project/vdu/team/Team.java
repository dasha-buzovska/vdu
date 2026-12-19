package com.project.vdu.team;

import com.project.vdu.region.Region;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "teams")
public class Team {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String name;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "region_id")
	private Region region;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	protected Team() {
	}

	public Team(String name) {
		this.name = name;
	}

	public Team(String name, Region region) {
		this.name = name;
		this.region = region;
	}

	public void update(String name, Region region) {
		this.name = name;
		this.region = region;
	}

	@PrePersist
	private void setCreatedAt() {
		if (createdAt == null) {
			createdAt = LocalDateTime.now();
		}
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public Region getRegion() {
		return region;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
}

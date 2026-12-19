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
import java.util.Locale;

@Entity
@Table(name = "teams")
public class Team {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String name;

	@Column(name = "name_normalized", nullable = false)
	private String normalizedName;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "region_id")
	private Region region;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	protected Team() {
	}

	public Team(String name) {
		setName(name);
	}

	public Team(String name, Region region) {
		setName(name);
		this.region = region;
	}

	public void update(String name, Region region) {
		setName(name);
		this.region = region;
	}

	private void setName(String name) {
		this.name = name.trim();
		this.normalizedName = this.name.toLowerCase(Locale.ROOT);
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

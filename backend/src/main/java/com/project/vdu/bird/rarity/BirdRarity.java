package com.project.vdu.bird.rarity;

import com.project.vdu.bird.Bird;
import com.project.vdu.region.Region;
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

@Entity
@Table(name = "bird_rarities")
public class BirdRarity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "bird_id", nullable = false)
	private Bird bird;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private BirdRarityStatus status;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "region_id")
	private Region region;

	@Enumerated(EnumType.STRING)
	@Column(length = 16)
	private BirdSeason season;

	@Column(name = "rare_record")
	private Boolean rareRecord;

	protected BirdRarity() {
	}

	public BirdRarity(Bird bird, BirdRarityStatus status, Region region, BirdSeason season) {
		this.bird = bird;
		update(status, region, season);
	}

	public void update(BirdRarityStatus status, Region region, BirdSeason season) {
		this.status = status;
		this.region = region;
		this.season = season;
		this.rareRecord = status == BirdRarityStatus.RARE ? Boolean.TRUE : null;
	}
	public Long getId() {
		return id;
	}

	public Bird getBird() {
		return bird;
	}

	public BirdRarityStatus getStatus() {
		return status;
	}

	public Region getRegion() {
		return region;
	}

	public BirdSeason getSeason() {
		return season;
	}
}

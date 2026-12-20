package com.project.vdu.bird;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Locale;

@Entity
@Table(name = "birds")
public class Bird {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "name_uk", nullable = false, unique = true, length = 100)
	private String nameUk;

	@Column(name = "name_latin", nullable = false, length = 100)
	private String nameLatin;

	@Column(name = "name_latin_normalized", nullable = false, unique = true, length = 100)
	private String normalizedLatinName;

	@Column(name = "name_uk_normalized", nullable = false, length = 100)
	private String normalizedUkrainianName;

	protected Bird() {
	}

	public Bird(String nameUk, String nameLatin) {
		setNames(nameUk, nameLatin);
	}

	public void update(String nameUk, String nameLatin) {
		setNames(nameUk, nameLatin);
	}

	private void setNames(String nameUk, String nameLatin) {
		this.nameUk = nameUk.trim();
		this.nameLatin = nameLatin.trim();
		this.normalizedLatinName = this.nameLatin.toLowerCase(Locale.ROOT);
		this.normalizedUkrainianName = this.nameUk.toLowerCase(Locale.ROOT);
	}

	public Long getId() {
		return id;
	}

	public String getNameUk() {
		return nameUk;
	}

	public String getNameLatin() {
		return nameLatin;
	}

	public String getNormalizedLatinName() {
		return normalizedLatinName;
	}

	public String getNormalizedUkrainianName() {
		return normalizedUkrainianName;
	}
}

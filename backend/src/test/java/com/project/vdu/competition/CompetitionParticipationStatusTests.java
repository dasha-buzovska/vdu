package com.project.vdu.competition;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class CompetitionParticipationStatusTests {

	@Test
	void determinesStatusAtEveryCompetitionDateBoundary() {
		LocalDate startDate = LocalDate.of(2026, 12, 26);
		LocalDate endDate = LocalDate.of(2026, 12, 28);

		assertThat(CompetitionParticipationStatus.fromDates(
				startDate, endDate, startDate.minusDays(1)))
				.isEqualTo(CompetitionParticipationStatus.NOT_STARTED);
		assertThat(CompetitionParticipationStatus.fromDates(
				startDate, endDate, startDate))
				.isEqualTo(CompetitionParticipationStatus.IN_PROGRESS);
		assertThat(CompetitionParticipationStatus.fromDates(
				startDate, endDate, startDate.plusDays(1)))
				.isEqualTo(CompetitionParticipationStatus.IN_PROGRESS);
		assertThat(CompetitionParticipationStatus.fromDates(
				startDate, endDate, endDate))
				.isEqualTo(CompetitionParticipationStatus.IN_PROGRESS);
		assertThat(CompetitionParticipationStatus.fromDates(
				startDate, endDate, endDate.plusDays(1)))
				.isEqualTo(CompetitionParticipationStatus.FINISHED);
	}
}

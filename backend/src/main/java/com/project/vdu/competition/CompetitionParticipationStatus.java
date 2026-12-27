package com.project.vdu.competition;

import java.time.LocalDate;

public enum CompetitionParticipationStatus {
	NOT_STARTED,
	IN_PROGRESS,
	FINISHED;

	public static CompetitionParticipationStatus fromDates(
			LocalDate startDate,
			LocalDate endDate,
			LocalDate currentDate) {
		if (currentDate.isBefore(startDate)) {
			return NOT_STARTED;
		}
		if (currentDate.isAfter(endDate)) {
			return FINISHED;
		}
		return IN_PROGRESS;
	}
}

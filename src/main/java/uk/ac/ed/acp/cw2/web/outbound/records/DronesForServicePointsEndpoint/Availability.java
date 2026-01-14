package uk.ac.ed.acp.cw2.web.outbound.records.DronesForServicePointsEndpoint;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

public record Availability(String dayOfWeek, String from, String until) {

  public Availability {
    if (dayOfWeek == null || dayOfWeek.isBlank()) {
      throw new IllegalArgumentException("dayOfWeek must be provided");
    }
    if (from == null || from.isBlank()) {
      throw new IllegalArgumentException("from must be provided");
    }
    if (until == null || until.isBlank()) {
      throw new IllegalArgumentException("until must be provided");
    }

    // Validate dayOfWeek
    try {
      DayOfWeek.valueOf(dayOfWeek);
    } catch (IllegalArgumentException e) {
      throw new IllegalArgumentException("dayOfWeek must be a valid DayOfWeek (e.g., MONDAY)", e);
    }

    // Validate times
    LocalTime fromTime;
    LocalTime untilTime;
    try {
      fromTime = LocalTime.parse(from);
    } catch (DateTimeParseException e) {
      throw new IllegalArgumentException("from must be in HH:mm format", e);
    }
    try {
      untilTime = LocalTime.parse(until);
    } catch (DateTimeParseException e) {
      throw new IllegalArgumentException("until must be in HH:mm format", e);
    }

    // Validate ordering (no cross-midnight)
    if (fromTime.isAfter(untilTime)) {
      throw new IllegalArgumentException("from must be before or equal to until");
    }
  }
}

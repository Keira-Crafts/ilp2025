package uk.ac.ed.acp.cw2.domain.records;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MedDispatchRec(
    // this is the delivery id
    @NotNull(message = "ID must be defined") Integer id,

    // Optional
    LocalDate date,

    // Optional
    LocalTime time,
    @NotNull(message = "Requirements must be defined") requirements requirements,
    @NotNull(message = "Delivery must be defined") Position delivery) {
  // returns the schedule of the order as a timestamp
  public LocalTime requestedAtTime() {
    if (date == null && time == null) {
      return null;
    }
    if (time == null) return null;
    return time;
  }

  public LocalDate requestedAtDate() {
    if (date == null && time == null) {
      return null;
    }
    if (date == null) return null;
    return date;
  }
}

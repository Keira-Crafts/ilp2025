package uk.ac.ed.acp.cw2.domain.records;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record StartAndAngle(
    @Valid @NotNull(message = "Start must not be null") Position start,
    @NotNull(message = "Angle cannot be null") Double angle) {

  private static final List<Double> ALLOWED_ANGLES =
      List.of(
          0.0, 22.5, 45.0, 67.5, 90.0, 112.5, 135.0, 157.5, 180.0, 202.5, 225.0, 247.5, 270.0,
          292.5, 315.0, 337.5);

  public StartAndAngle {
    if (!ALLOWED_ANGLES.contains(angle)) {
      throw new IllegalArgumentException("Invalid angle: " + angle);
    }
  }
}

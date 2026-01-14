package uk.ac.ed.acp.cw2.domain.records;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotNull;
import uk.ac.ed.acp.cw2.domain.StrictDoubleDeserializer;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Position(
    @NotNull(message = "The latitude of the position must be defined")
        @JsonDeserialize(using = StrictDoubleDeserializer.class)
        Double lat,
    @NotNull(message = "The longitude of the position must be defined")
        @JsonDeserialize(using = StrictDoubleDeserializer.class)
        Double lng) {

  public Position {
    if (lat != null && (lat < -90 || lat > 90)) {
      throw new IllegalArgumentException("Latitude must be between -90 and 90");
    }
    if (lng != null && (lng < -180 || lng > 180)) {
      throw new IllegalArgumentException("Longitude must be between -180 and 180");
    }
  }
}

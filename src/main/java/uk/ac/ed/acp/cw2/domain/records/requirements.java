package uk.ac.ed.acp.cw2.domain.records;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotNull;
import uk.ac.ed.acp.cw2.domain.StrictDoubleDeserializer;

@JsonIgnoreProperties(ignoreUnknown = true)
public record requirements(
    @NotNull(message = "Capacity must be defined")
        @JsonDeserialize(using = StrictDoubleDeserializer.class)
        Double capacity,

    // Optional. If not present, default false.
    Boolean cooling,

    // Optional. If not present, default false.
    Boolean heating,

    /* Optional. If not present, null.
      this is the max cost allowed for this delivery.
    */
    @JsonDeserialize(using = StrictDoubleDeserializer.class) Double maxCost) {

  public requirements {
    /* set defaults for cooling, heating, and maxCost in case they are not initialised
    since they are optional. cooling and heating must be assumed false if they are
    not present.
     */
    if (cooling == null) cooling = false;
    if (heating == null) heating = false;
    if (maxCost == null || maxCost == 0.0) {
      maxCost = 10000000.0;
    }
    /*
    Cooling / heating are either / or (you can either have cooling or heating)
     */
    if (cooling && heating) {
      throw new IllegalArgumentException("Cooling and heating cannot both be true.");
    }
  }
}

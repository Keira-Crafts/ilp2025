package uk.ac.ed.acp.cw2.domain.records;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PositionsPair(
    @Valid @NotNull(message = "Position1 must not be null") Position position1,
    @Valid @NotNull(message = "Position2 must not be null") Position position2) {}

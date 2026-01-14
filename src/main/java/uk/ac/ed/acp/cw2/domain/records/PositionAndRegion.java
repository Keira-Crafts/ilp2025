package uk.ac.ed.acp.cw2.domain.records;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PositionAndRegion(
    @NotNull(message = "Position must be provided") @Valid Position position,
    @NotNull(message = "Region must be provided") @Valid Region region) {}

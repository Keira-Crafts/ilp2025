package uk.ac.ed.acp.cw2.web.outbound.records.DronesEndpoint;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Capability(
    Boolean cooling,
    Boolean heating,
    Double capacity,
    Integer maxMoves,
    Double costPerMove,
    Double costInitial,
    Double costFinal) {

  public Capability {
    // Required fields
    if (cooling == null) throw new IllegalArgumentException("cooling must be provided");
    if (heating == null) throw new IllegalArgumentException("heating must be provided");
    if (capacity == null) throw new IllegalArgumentException("capacity must be provided");
    if (maxMoves == null) throw new IllegalArgumentException("maxMoves must be provided");
    if (costPerMove == null) throw new IllegalArgumentException("costPerMove must be provided");
    if (costInitial == null) throw new IllegalArgumentException("costInitial must be provided");
    if (costFinal == null) throw new IllegalArgumentException("costFinal must be provided");
  }
}

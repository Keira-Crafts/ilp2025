package uk.ac.ed.acp.cw2.web.outbound.records.DronesEndpoint;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Drone(String id, String name, Capability capability) {}

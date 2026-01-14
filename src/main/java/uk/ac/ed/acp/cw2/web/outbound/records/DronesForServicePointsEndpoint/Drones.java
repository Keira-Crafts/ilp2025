package uk.ac.ed.acp.cw2.web.outbound.records.DronesForServicePointsEndpoint;

import java.util.List;

public record Drones(String id, List<Availability> availability) {}

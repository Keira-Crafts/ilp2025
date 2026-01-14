package uk.ac.ed.acp.cw2.web.outbound.records.ServicePointsEndpoint;

import uk.ac.ed.acp.cw2.domain.records.Position;

public record ServicePoints(String name, Integer id, Position location) {}

package uk.ac.ed.acp.cw2.web.outbound.records.RestrictedAreasEndpoint;

import java.util.List;
import uk.ac.ed.acp.cw2.domain.records.Position;

public record RestrictedArea(String name, Integer id, List<Position> vertices) {}

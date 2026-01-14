package uk.ac.ed.acp.cw2.domain.records.pathAlgorithmRecords;

import java.util.List;

public record CalcDeliveryPathResponse(
    Double totalCost, Integer totalMoves, List<DronePath> dronePaths) {}

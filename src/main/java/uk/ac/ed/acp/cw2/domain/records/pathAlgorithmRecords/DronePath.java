package uk.ac.ed.acp.cw2.domain.records.pathAlgorithmRecords;

import java.util.List;

public record DronePath(String droneId, List<DeliveryPath> deliveries) {}

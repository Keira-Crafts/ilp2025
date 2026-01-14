package uk.ac.ed.acp.cw2.domain.records.pathAlgorithmRecords;

import java.util.List;
import uk.ac.ed.acp.cw2.domain.records.Position;

public record DeliveryPath(
    Integer deliveryId,
    List<Position> flightPath // includes the “hover” (duplicate point) at the delivery
    ) {}

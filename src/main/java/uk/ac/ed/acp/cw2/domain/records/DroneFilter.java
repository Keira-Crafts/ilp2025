package uk.ac.ed.acp.cw2.domain.records;

import java.util.List;

public record DroneFilter(
    /* This filter is based on the fields of the MedDispatchRec, and its auxiliary record,
      MedDispatchRequirements.
      1) ids refers to the ids of the drones that are available in terms of date and time.
      2) whether the dispatch needs cooling: set to true if at least one order needs cooling
      3) whether the dispatch needs heating: set to true if at least one order needs heating
      4) minCapacity, this is the minimum capacity the drone has to handle. it's the sum of the capacities of each of the orders within the dispatch
      5) maxCosts, this is a list of the costs needed for each of the orders within the dispatch
    */
    List<String> ids,
    Boolean heating,
    Boolean cooling,
    Double minCapacity,
    List<Double> maxCosts,
    List<Position> deliveryCoordinates) {}

package uk.ac.ed.acp.cw2.domain.droneService;

import java.time.LocalTime;
import java.util.*;
import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import uk.ac.ed.acp.cw2.domain.DroneRepository;
import uk.ac.ed.acp.cw2.domain.exceptions.PolygonIsInvalidException;
import uk.ac.ed.acp.cw2.domain.records.*;
import uk.ac.ed.acp.cw2.domain.records.pathAlgorithmRecords.CalcDeliveryPathResponse;
import uk.ac.ed.acp.cw2.domain.records.pathAlgorithmRecords.DeliveryPath;
import uk.ac.ed.acp.cw2.domain.records.pathAlgorithmRecords.DronePath;
import uk.ac.ed.acp.cw2.web.outbound.IlpClient;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesEndpoint.Capability;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesEndpoint.Drone;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesForServicePointsEndpoint.Availability;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesForServicePointsEndpoint.Drones;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesForServicePointsEndpoint.DronesForServicePoints;
import uk.ac.ed.acp.cw2.web.outbound.records.ServicePointsEndpoint.ServicePoints;

@Service
public class DroneService {
  private final IlpClient ilpClient;
  @Getter private final DroneRepository droneRepository;
  private static final double R = 6371000.0; // Earth radius in meters
  private static final double DISTANCE = 1.0; // default step in meters
  private static final double ANGULAR_DISTANCE = DISTANCE / R;
  private static final Double ROUNDING_TOLERANCE = 1e-5;
  private static final double STEP_SIZE = 0.00015;

  public DroneService(DroneRepository droneRepository, IlpClient ilpClient) {
    this.droneRepository = droneRepository;
    this.ilpClient = ilpClient;
  }

  public double getAngularDistance() {
    return ANGULAR_DISTANCE;
  }

  public List<Drone> listAvailableDrones(List<MedDispatchRec> dispatches) {
    if (dispatches.isEmpty()) return List.of();
    List<String> droneIDs =
        filterDronesBasedOnTimeAndDate(dispatches, ilpClient.fetchDronesForServicePoints());
    if (droneIDs.isEmpty()) {
      return List.of();
    }

    DroneFilter filter = buildDroneFilter(dispatches, droneIDs);
    List<Drone> dronesBasedOnReqs = filterDronesBasedOnReqs(filter, ilpClient.fetchDrones());
    if (dronesBasedOnReqs.isEmpty()) {
      return List.of();
    }
    return dronesBasedOnReqs;
  }

  public List<Drone> listAvailableDrones(
      List<MedDispatchRec> perm, List<Double> maxCosts, int moves, DronesForServicePoints spa) {
    List<String> droneIDs = filterDronesBasedOnTimeAndDate(perm, List.of(spa));
    List<Drone> drones = ilpClient.fetchDrones();
    if (droneIDs.isEmpty()) {
      return List.of();
    }
    DroneFilter filter = buildDroneFilter(perm, droneIDs);
    DroneFilter newFilter =
        new DroneFilter(
            filter.ids(),
            filter.heating(),
            filter.cooling(),
            filter.minCapacity(),
            maxCosts,
            filter.deliveryCoordinates());
    List<Drone> droneIDsBasedOnReqs = filterDronesBasedOnReqs(newFilter, drones, moves);
    if (droneIDsBasedOnReqs.isEmpty()) {
      return List.of();
    }
    return droneIDsBasedOnReqs;
  }

  protected List<Drone> filterDronesBasedOnReqs(
      DroneFilter filter, List<Drone> drones, int movesForThisPlan) {
    if (filter.ids().isEmpty()) {
      return List.of();
    }
    int numOrders = filter.maxCosts().size();
    return drones.stream()
        .filter(drone -> filter.ids().contains(drone.id()))
        .filter(drone -> (!filter.heating() || filter.heating() == drone.capability().heating()))
        .filter(drone -> (!filter.cooling() || filter.cooling() == drone.capability().cooling()))
        .filter(drone -> drone.capability().capacity() >= filter.minCapacity())
        .filter(drone -> (movesForThisPlan <= drone.capability().maxMoves()))
        .filter(
            drone -> {
              Capability cap = drone.capability();
              // Simplification. we will split the cost of the plan across all the orders equally
              double droneCostPerOrder =
                  (movesForThisPlan * cap.costPerMove() + cap.costInitial() + cap.costFinal())
                      / numOrders;
              return filter.maxCosts().stream()
                  .allMatch(orderMaxCost -> (droneCostPerOrder <= orderMaxCost));
            })
        .toList();
  }

  protected List<String> filterDronesBasedOnTimeAndDate(
      List<MedDispatchRec> dispatches,
      List<DronesForServicePoints> servicePointsDroneAvailabilities) {
    var orderDates =
        dispatches.stream().map(MedDispatchRec::requestedAtDate).filter(Objects::nonNull).toList();
    var orderTimes =
        dispatches.stream().map(MedDispatchRec::requestedAtTime).filter(Objects::nonNull).toList();

    return servicePointsDroneAvailabilities.stream()
        .map(DronesForServicePoints::drones)
        .flatMap(List::stream)
        .filter(
            drone -> {
              List<Availability> droneAvailabilities = drone.availability();
              // --- First filter through only dates (compare by day of week)
              if (!orderDates.isEmpty()) {
                return orderDates.stream()
                    .allMatch(
                        date ->
                            droneAvailabilities.stream()
                                .anyMatch(
                                    a ->
                                        a.dayOfWeek()
                                            .equalsIgnoreCase(date.getDayOfWeek().name())));
              }
              // --- Then filter through only times (compare by time range)
              if (!orderTimes.isEmpty()) {
                return orderTimes.stream()
                    .allMatch(
                        time ->
                            droneAvailabilities.stream()
                                .anyMatch(
                                    a -> {
                                      LocalTime from = LocalTime.parse(a.from());
                                      LocalTime until = LocalTime.parse(a.until());
                                      return !time.isBefore(from) && !time.isAfter(until);
                                    }));
              }

              // --- CASE 3: no time or date specified (accept all)
              return true;
            })
        .map(Drones::id)
        .toList();
  }

  public int getMoveCountEstimate(String droneID, DroneFilter filter) {
    Position positionOfServicePoint = getServicePointPositionForDrone(droneID);
    List<Position> travelPath = new ArrayList<>();
    travelPath.add(positionOfServicePoint);
    travelPath.addAll(filter.deliveryCoordinates());
    travelPath.add(positionOfServicePoint);
    return countSteps(travelPath);
  }

  protected List<Drone> filterDronesBasedOnReqs(DroneFilter filter, List<Drone> drones) {
    if (filter.ids().isEmpty()) {
      return List.of();
    }
    int numOrders = filter.maxCosts().size();
    return drones.stream()
        .filter(drone -> filter.ids().contains(drone.id()))
        .filter(drone -> (!filter.heating() || filter.heating() == drone.capability().heating()))
        .filter(drone -> (!filter.cooling() || filter.cooling() == drone.capability().cooling()))
        .filter(drone -> drone.capability().capacity() >= filter.minCapacity())
        .filter(
            drone -> {
              int moveCountEstimate = getMoveCountEstimate(drone.id(), filter);
              System.out.println("this is the move count estimate " + moveCountEstimate);

              Capability cap = drone.capability();

              // 1) movement constraint
              if (moveCountEstimate > cap.maxMoves()) {
                return false;
              }

              // 2) cost constraint
              double droneCostPerOrder =
                  (moveCountEstimate * cap.costPerMove() + cap.costInitial() + cap.costFinal())
                      / numOrders;

              return filter.maxCosts().stream().allMatch(maxCost -> droneCostPerOrder <= maxCost);
            })
        .toList();
  }

  public static int countSteps(List<Position> points) {
    // estimating the path moves by asking the question: how many steps are there in the straight
    // lines between each pair of coordinates.
    // of course there is the assumption that the certain permutation of the dispatches is a valid
    // path which might not be the case.
    // this is a silly assumption but it's what we've got at the moment.
    // it's silly because this permutation might not work and might be much shorter (don't know how
    // much) than the permuation that would actually work.
    if (points == null || points.size() < 2) return 0;

    int totalSteps = 0;

    for (int i = 0; i < points.size() - 1; i++) {
      Position a = points.get(i);
      Position b = points.get(i + 1);

      double dLat = Math.abs(b.lat() - a.lat());
      double dLng = Math.abs(b.lng() - a.lng());

      // how many increments needed for this segment
      int steps = (int) Math.ceil(Math.max(dLat, dLng) / STEP_SIZE);

      totalSteps += steps;
    }

    return totalSteps;
  }

  public Drone getDroneWithID(String id) throws ResponseStatusException {
    List<Drone> drones = ilpClient.fetchDrones();
    return drones.stream()
        .filter(drone -> drone.id().equals(id))
        .findAny()
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found"));
  }

  public Position getServicePointPositionForDrone(String droneId) {

    // 1. Get the service point ID for this drone
    Integer servicePointId =
        ilpClient.fetchDronesForServicePoints().stream()
            .filter(sp -> sp.drones().stream().anyMatch(d -> d.id().equals(droneId)))
            .findFirst()
            .map(DronesForServicePoints::servicePointId)
            .orElse(null);

    // 2. Fetch the service point position
    return ilpClient.fetchServicePoints().stream()
        .filter(sp -> sp.id().equals(servicePointId))
        .findFirst()
        .map(ServicePoints::location)
        .orElse(null);
  }

  protected DroneFilter buildDroneFilter(List<MedDispatchRec> dispatches, List<String> droneIDs) {
    boolean needsCooling = false;
    boolean needsHeating = false;
    double totalCapacity = 0.0;
    List<Double> maxCosts = new ArrayList<>();
    List<Position> deliveryCoordinates = new ArrayList<>();
    for (MedDispatchRec rec : dispatches) {
      requirements req = rec.requirements();
      if (req.cooling()) {
        needsCooling = true;
      }
      if (req.heating()) {
        needsHeating = true;
      }
      totalCapacity += req.capacity();
      maxCosts.add(req.maxCost());
      deliveryCoordinates.add(rec.delivery());
    }

    return new DroneFilter(
        droneIDs, needsHeating, needsCooling, totalCapacity, maxCosts, deliveryCoordinates);
  }

  public double calculateEuclideanDistance(PositionsPair positions) {
    double differenceInLng = positions.position1().lng() - positions.position2().lng();
    double differenceInLat = positions.position1().lat() - positions.position2().lat();
    return Math.sqrt(differenceInLng * differenceInLng + differenceInLat * differenceInLat);
  }

  private boolean closingVertexExists(List<Position> vertices) {
    Position first = vertices.getFirst();
    Position last = vertices.getLast();
    return Math.abs(first.lat() - last.lat()) < ROUNDING_TOLERANCE
        && Math.abs(first.lng() - last.lng()) < ROUNDING_TOLERANCE;
  }

  protected boolean hasAtLeastThreeUniqueVertices(List<Position> vertices)
      throws PolygonIsInvalidException {
    if (vertices == null) {
      throw new PolygonIsInvalidException();
    }
    if (vertices.size() < 3) {
      return false;
    }

    Set<String> uniqueVertices = new HashSet<>();

    for (Position p : vertices) {
      double roundedLat = p.lat();
      double roundedLng = p.lng();
      uniqueVertices.add(roundedLat + "," + roundedLng);
    }

    return uniqueVertices.size() >= 3;
  }

  public boolean isPointInPolygon(double x, double y, List<Position> vertices)
      throws PolygonIsInvalidException {
    if (!hasAtLeastThreeUniqueVertices(vertices) || !closingVertexExists(vertices)) {
      throw new PolygonIsInvalidException();
    }
    for (Position v : vertices) {
      if (Math.abs(v.lat() - y) < 1e-10 && Math.abs(v.lng() - x) < 1e-10) {
        return true;
      }
    }
    boolean inside = false;
    for (int i = 0, j = vertices.size() - 1; i < vertices.size(); j = i++) {
      double xi = vertices.get(i).lng(), yi = vertices.get(i).lat();
      double xj = vertices.get(j).lng(), yj = vertices.get(j).lat();

      if (((yi > y) != (yj > y)) && (x < (xj - xi) * (y - yi) / (yj - yi) + xi)) {
        inside = !inside;
      }
    }
    return inside;
  }

  public Position moveToNextPosition(Double latRad, Double lngRad, Double bearingRad) {
    double newLatRad =
        Math.asin(
            Math.sin(latRad) * Math.cos(getAngularDistance())
                + Math.cos(latRad) * Math.sin(getAngularDistance()) * Math.cos(bearingRad));

    double newLngRad =
        lngRad
            + Math.atan2(
                Math.sin(bearingRad) * Math.sin(getAngularDistance()) * Math.cos(latRad),
                Math.cos(getAngularDistance()) - Math.sin(latRad) * Math.sin(newLatRad));

    // normalize longitude to [-π, π]
    newLngRad = (newLngRad + Math.PI * 3) % (Math.PI * 2) - Math.PI;

    return new Position(Math.toDegrees(newLatRad), Math.toDegrees(newLngRad));
  }

  public Map<String, Object> findGeoJsonInformation(CalcDeliveryPathResponse response) {
    // Extract that one drone’s full coordinate sequence
    if (response.dronePaths().size() != 1) {
      throw new IllegalStateException(
          "Input did not result in a single-drone delivery path as required.");
    }
    DronePath dronePath = response.dronePaths().getFirst();
    List<Position> coords = new ArrayList<>();
    for (DeliveryPath dp : dronePath.deliveries()) {
      coords.addAll(dp.flightPath());
    }
    // Build GeoJSON LineString: list of [lng, lat] arrays
    List<List<Double>> geoCoords =
        coords.stream().map(p -> Arrays.asList(p.lng(), p.lat())).toList();
    // Return a valid GeoJSON object
    return Map.of("type", "LineString", "coordinates", geoCoords);
  }
}

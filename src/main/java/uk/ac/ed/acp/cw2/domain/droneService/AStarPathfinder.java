package uk.ac.ed.acp.cw2.domain.droneService;

import java.util.*;
import uk.ac.ed.acp.cw2.domain.DroneRepository;
import uk.ac.ed.acp.cw2.domain.records.Position;
import uk.ac.ed.acp.cw2.domain.records.PositionsPair;
import uk.ac.ed.acp.cw2.web.outbound.IlpClient;
import uk.ac.ed.acp.cw2.web.outbound.records.RestrictedAreasEndpoint.RestrictedArea;

public class AStarPathfinder {
  private DroneService droneService;
  private final List<RestrictedArea> restrictedAreas;

  private final List<Double> ALLOWED_ANGLES =
      List.of(
          0.0, 22.5, 45.0, 67.5, 90.0, 112.5, 135.0, 157.5, 180.0, 202.5, 225.0, 247.5, 270.0,
          292.5, 315.0, 337.5);
  private final double STEP_SIZE = 0.00015;
  private final double DISTANCE_TOLERANCE = 0.00015;

  public AStarPathfinder(
      IlpClient ilpClient, DroneRepository droneRepository, List<RestrictedArea> restrictedAreas) {
    this.droneService = new DroneService(droneRepository, ilpClient);
    this.restrictedAreas = restrictedAreas != null ? restrictedAreas : List.of();
  }

  // ====================================================
  // ===============   A* Main Method   =================
  // ====================================================
  public List<Position> findPath(Position start, Position goal) {
    Map<Position, Double> gScore = new HashMap<>();
    Map<Position, Double> fScore = new HashMap<>();
    Map<Position, Position> cameFrom = new HashMap<>();

    /* The Position with the smaller f-score (g + h) has higher priority.
    This tells the priority queue how to organise elements when the priority queue has
    elements inserted or removed.
     */
    Comparator<Position> cmp =
        Comparator.comparingDouble(p -> fScore.getOrDefault(p, Double.POSITIVE_INFINITY));

    // let Q be a priority queue, base it on the comparator
    PriorityQueue<Position> openSet = new PriorityQueue<>(cmp);
    // these are the positions labelled as explored
    Set<Position> closedSet = new HashSet<>(); // allNodes?
    // cost[source] := 0
    gScore.put(start, 0.0);
    // Q.add_with_priority(source, 0)
    openSet.add(start);
    // fscore[source] := heuristic(source)
    fScore.put(start, heuristic(start, goal));

    // while Q is not empty do
    while (!openSet.isEmpty()) {
      // u := Q.extract_min()
      Position current = openSet.poll();

      // if u is goal then
      if (droneService.calculateEuclideanDistance(new PositionsPair(current, goal))
          <= DISTANCE_TOLERANCE) {
        // return calculatePath(parent, goal)
        return reconstructPath(cameFrom, current, goal);
      }

      // if u is not labelled as explored.
      if (!closedSet.contains(current)) {
        // label u as explored
        closedSet.add(current);
      }
      // for all edges from u to v
      for (Position neighbor : generateValidNeighbors(current)) {
        //  if v is not labelled as explored.
        if (closedSet.contains(neighbor)) continue;
        // new_cost = cost[u] + Graph.Edges(u,v)
        double tentativeG = gScore.getOrDefault(current, Double.POSITIVE_INFINITY) + STEP_SIZE;
        // cost[v]
        double existingG = gScore.getOrDefault(neighbor, Double.POSITIVE_INFINITY);
        // if new_cost < cost[v] then
        if (tentativeG < existingG) {
          // parent[v] := u
          cameFrom.put(neighbor, current);
          // cost[v] := new_cost
          gScore.put(neighbor, tentativeG);
          // fscore[v] := new_cost + heuristic(v)
          fScore.put(neighbor, tentativeG + heuristic(neighbor, goal));
          // Q. add_with_priority (v, fscore[v]) ==> we store the fscore of the neighbour in the
          // fScore hashMap
          openSet.add(neighbor);
        }
      }
    }

    // Path not found
    return List.of();
  }

  private List<Position> reconstructPath(
      Map<Position, Position> cameFrom, Position finalNode, Position goal) {

    List<Position> path = new ArrayList<>();
    Position curr = finalNode;
    path.add(curr);
    while (cameFrom.containsKey(curr)) {
      curr = cameFrom.get(curr);
      path.add(curr);
    }
    Collections.reverse(path);
    Position deliveryPoint = stepTowardGoal(finalNode, goal);
    path.add(deliveryPoint);
    path.add(deliveryPoint);
    return path;
  }

  private Position nextPosition(Position p, double angleDegrees) {
    Double angleRadians = Math.toRadians(angleDegrees);
    Double newLat = p.lat() + Math.sin(angleRadians) * STEP_SIZE;
    Double newLng = p.lng() + Math.cos(angleRadians) * STEP_SIZE;
    return new Position(newLat, newLng);
  }

  private Position stepTowardGoal(Position finalNode, Position goal) {
    for (double angle : ALLOWED_ANGLES) {
      Position p = nextPosition(finalNode, angle);
      double distToGoal = droneService.calculateEuclideanDistance(new PositionsPair(p, goal));
      if (distToGoal <= STEP_SIZE) {
        return p;
      }
    }
    return nextPosition(finalNode, 0.0);
  }

  private double heuristic(Position from, Position to) {
    return droneService.calculateEuclideanDistance(new PositionsPair(from, to));
  }

  private List<Position> generateValidNeighbors(Position current) {
    List<Position> neighbors = new ArrayList<>();
    for (Double angle : ALLOWED_ANGLES) {
      Position next = nextPosition(current, angle);
      boolean illegal = false;
      for (RestrictedArea area : restrictedAreas) {
        List<Position> poly = area.vertices();
        if (droneService.isPointInPolygon(next.lng(), next.lat(), poly)) {
          illegal = true;
          break;
        }
        if (segmentIntersectsPolygon(current, next, poly)) {
          illegal = true;
          break;
        }
      }
      if (!illegal) {
        neighbors.add(next);
      }
    }
    return neighbors;
  }

  private Position intersection(Position a1, Position a2, Position b1, Position b2) {
    double a1x = a1.lng();
    double a1y = a1.lat();
    double a2x = a2.lng();
    double a2y = a2.lat();
    double b1x = b1.lng();
    double b1y = b1.lat();
    double b2x = b2.lng();
    double b2y = b2.lat();

    double alpha, beta;

    try {
      alpha =
          ((a1x - b1x) * (b1y - b2y) - (a1y - b1y) * (b1x - b2x))
              / ((a1x - a2x) * (b1y - b2y) - (a1y - a2y) * (b1x - b2x));

      beta =
          (-(a1x - a2x) * (a1y - b1y) + (a1x - b1x) * (a1y - a2y))
              / ((a1x - a2x) * (b1y - b2y) - (a1y - a2y) * (b1x - b2x));
    } catch (Exception e) {
      return null;
    }

    if (alpha < 0 || alpha > 1 || beta < 0 || beta > 1) return null;

    double x = b1x + beta * (b2x - b1x);
    double y = b1y + beta * (b2y - b1y);

    return new Position(y, x);
  }

  private boolean segmentIntersectsPolygon(Position a1, Position a2, List<Position> polygon) {
    int n = polygon.size();

    for (int i = 0; i < n - 1; i++) {
      Position b1 = polygon.get(i);
      Position b2 = polygon.get(i + 1);

      if (intersection(a1, a2, b1, b2) != null) return true;
    }

    return intersection(a1, a2, polygon.get(n - 1), polygon.getFirst()) != null;
  }
}

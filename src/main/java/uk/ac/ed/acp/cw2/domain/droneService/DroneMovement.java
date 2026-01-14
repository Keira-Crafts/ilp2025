package uk.ac.ed.acp.cw2.domain.droneService;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.paukov.combinatorics3.Generator;
import org.springframework.stereotype.Service;
import uk.ac.ed.acp.cw2.domain.DroneRepository;
import uk.ac.ed.acp.cw2.domain.records.MedDispatchRec;
import uk.ac.ed.acp.cw2.domain.records.Position;
import uk.ac.ed.acp.cw2.domain.records.pathAlgorithmRecords.CalcDeliveryPathResponse;
import uk.ac.ed.acp.cw2.domain.records.pathAlgorithmRecords.DeliveryPath;
import uk.ac.ed.acp.cw2.domain.records.pathAlgorithmRecords.DronePath;
import uk.ac.ed.acp.cw2.domain.records.requirements;
import uk.ac.ed.acp.cw2.web.outbound.IlpClient;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesEndpoint.Drone;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesForServicePointsEndpoint.DronesForServicePoints;
import uk.ac.ed.acp.cw2.web.outbound.records.RestrictedAreasEndpoint.RestrictedArea;
import uk.ac.ed.acp.cw2.web.outbound.records.ServicePointsEndpoint.ServicePoints;

@Service
public class DroneMovement {

    private final DroneService droneService;
    private final IlpClient ilpClient;
    private final DroneRepository droneRepository;

    private List<Drone> drones = List.of();
    private List<ServicePoints> servicePoints = List.of();
    public List<DronesForServicePoints> dronesForServicePoints = List.of();
    private AStarPathfinder aStarPathfinder;

    private final Map<String, List<Position>> cachedPaths = new HashMap<>();

    public DroneMovement(
            DroneRepository droneRepository, IlpClient ilpClient, DroneService droneService) {
        this.droneRepository = droneRepository;
        this.ilpClient = ilpClient;
        this.droneService = droneService;
    }

    public CalcDeliveryPathResponse calcDeliveryPath(List<MedDispatchRec> dispatches) {
        this.dronesForServicePoints = ilpClient.fetchDronesForServicePoints();
        this.drones = ilpClient.fetchDrones();
        this.servicePoints = ilpClient.fetchServicePoints();
        List<RestrictedArea> noFlyZones = ilpClient.fetchRestrictedAreas();
        this.aStarPathfinder = new AStarPathfinder(ilpClient, droneRepository, noFlyZones);
        cachedPaths.clear();

        List<MedDispatchRec> deliveriesRemaining = new ArrayList<>(dispatches);
        List<DronePath> dronePaths = new ArrayList<>();

        List<List<MedDispatchRec>> combos = allCombinationsDescendingLib(dispatches);

        while (!deliveriesRemaining.isEmpty()) {
            boolean assignedSomethingThisRound = false;
            int sizeBefore = deliveriesRemaining.size();

            for (List<MedDispatchRec> combo : combos) {
                if (combo.isEmpty() || !new HashSet<>(deliveriesRemaining).containsAll(combo)) continue;

                boolean assignedThisCombo = tryAssignCombo(combo, deliveriesRemaining, dronePaths);

                if (assignedThisCombo) {
                    assignedSomethingThisRound = true;
                    break;
                }
            }

            if (!assignedSomethingThisRound || deliveriesRemaining.size() == sizeBefore) {
                break;
            }
        }

        return buildCalcDeliveryPathResponse(dronePaths);
    }

    private List<Position> getCachedOrComputePath(Position from, Position to) {
        String key = from.lng() + "," + from.lat() + "->" + to.lng() + "," + to.lat();

        if (cachedPaths.containsKey(key)) {
            return cachedPaths.get(key);
        }

        List<Position> path = aStarPathfinder.findPath(from, to);

        cachedPaths.put(key, path);
        return path;
    }

    private static <T> List<List<T>> allCombinationsDescendingLib(List<T> list) {
        List<List<T>> result = new ArrayList<>();
        for (int k = 0; k <= list.size(); k++) {
            result.addAll(Generator.combination(list).simple(k).stream().toList());
        }
        result.sort((a, b) -> Integer.compare(b.size(), a.size()));
        return result;
    }

    private CalcDeliveryPathResponse buildCalcDeliveryPathResponse(List<DronePath> dronePaths) {
        int totalMoves = 0;
        double totalCost = 0.0;

        for (DronePath dp : dronePaths) {
            String droneId = dp.droneId();
            Drone drone = droneService.getDroneWithID(droneId);
            var cap = drone.capability();

            int movesForDrone = dp.deliveries().stream().mapToInt(d -> d.flightPath().size() - 1).sum();
            totalMoves += movesForDrone;

            double costForThisDrone =
                    cap.costInitial() + cap.costFinal() + movesForDrone * cap.costPerMove();
            totalCost += costForThisDrone;
        }
        return new CalcDeliveryPathResponse(totalCost, totalMoves, dronePaths);
    }

    private boolean tryAssignCombo(
            List<MedDispatchRec> combo,
            List<MedDispatchRec> deliveriesRemaining,
            List<DronePath> dronePaths) {

        List<Double> maxCosts =
                combo.stream().map(MedDispatchRec::requirements).map(requirements::maxCost).toList();

        if (servicePoints == null || servicePoints.isEmpty()) return false;

        for (ServicePoints sp : servicePoints) {
            DronePath assignment = tryAssignCombinationFromServicePoint(combo, sp, maxCosts);
            if (assignment != null) {
                deliveriesRemaining.removeIf(rem -> combo.stream().anyMatch(p -> p.id().equals(rem.id())));
                dronePaths.add(assignment);
                return true;
            }
        }

        return false;
    }

    private DronePath tryAssignCombinationFromServicePoint(
            List<MedDispatchRec> combination, ServicePoints sp, List<Double> maxCosts) {
        if (combination.isEmpty()) return null;

        var spaOpt =
                this.dronesForServicePoints.stream()
                        .filter(spa -> spa.servicePointId().equals(sp.id()))
                        .findFirst();

        if (spaOpt.isEmpty()) return null;

        AtomicInteger moves = new AtomicInteger(0);
        List<DeliveryPath> deliveries = buildAStarDeliveries(combination, sp, moves);

        if (deliveries == null || deliveries.isEmpty() || moves.get() == 0) return null;

        List<Drone> candidates =
                droneService.listAvailableDrones(combination, maxCosts, moves.get(), spaOpt.get());

        if (candidates == null || candidates.isEmpty()) return null;

        Drone drone = candidates.getFirst();
        return new DronePath(drone.id(), deliveries);
    }

    private List<DeliveryPath> buildAStarDeliveries(
            List<MedDispatchRec> perm, ServicePoints sp, AtomicInteger movesOut) {

        List<Position> targets = new ArrayList<>();
        targets.add(sp.location());
        perm.forEach(rec -> targets.add(rec.delivery()));
        targets.add(sp.location());

        List<DeliveryPath> deliveries = new ArrayList<>();
        int moves = 0;

        Position start = sp.location();

        for (int i = 0; i < targets.size() - 1; i++) {
            Position target = targets.get(i + 1);
            if (start.equals(target)) continue;

            List<Position> path = getCachedOrComputePath(start, target);
            if (path == null || path.isEmpty()) return null;

            List<Position> flightPath = new ArrayList<>(path);

            if (i < perm.size()) {
                deliveries.add(new DeliveryPath(perm.get(i).id(), flightPath));
            } else {
                List<Position> cleaned = new ArrayList<>(path);
                cleaned.removeLast();
                deliveries.add(new DeliveryPath(null, cleaned));
            }

            moves += flightPath.size();
            start = flightPath.getLast();
        }

        movesOut.set(moves);
        return deliveries;
    }
}

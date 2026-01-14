package uk.ac.ed.acp.cw2.web.outbound;

import jakarta.annotation.PostConstruct;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesEndpoint.Drone;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesForServicePointsEndpoint.DronesForServicePoints;
import uk.ac.ed.acp.cw2.web.outbound.records.RestrictedAreasEndpoint.RestrictedArea;
import uk.ac.ed.acp.cw2.web.outbound.records.ServicePointsEndpoint.ServicePoints;

@Component
@ConditionalOnProperty(name = "ilp.startup-validation.enabled", havingValue = "true", matchIfMissing = true)
public class IlpStartupValidator {

    private IlpClient ilpClient;

    public IlpStartupValidator(IlpClient ilpClient) {
        this.ilpClient = ilpClient;
    }

    @PostConstruct
    void validateIlpDataPresent() {
        // Any exception here will FAIL context refresh => app "stops"
        List<Drone> drones = ilpClient.fetchDrones();
        List<ServicePoints> sps = ilpClient.fetchServicePoints();
        List<DronesForServicePoints> dfsps = ilpClient.fetchDronesForServicePoints();
        List<RestrictedArea> nfz = ilpClient.fetchRestrictedAreas();

        if (drones == null || drones.isEmpty()) throw new IllegalStateException("ILP returned no drones");
        if (sps == null || sps.isEmpty()) throw new IllegalStateException("ILP returned no service points");
        if (dfsps == null || dfsps.isEmpty()) throw new IllegalStateException("ILP returned no drones-for-service-points");
        if (nfz == null || nfz.isEmpty()) throw new IllegalStateException("ILP returned no restricted areas");
    }
}

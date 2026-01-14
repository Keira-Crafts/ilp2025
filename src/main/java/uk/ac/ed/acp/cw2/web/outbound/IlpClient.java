package uk.ac.ed.acp.cw2.web.outbound;

import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesEndpoint.Drone;
import uk.ac.ed.acp.cw2.web.outbound.records.DronesForServicePointsEndpoint.DronesForServicePoints;
import uk.ac.ed.acp.cw2.web.outbound.records.RestrictedAreasEndpoint.RestrictedArea;
import uk.ac.ed.acp.cw2.web.outbound.records.ServicePointsEndpoint.ServicePoints;

@Service
public class IlpClient {

  private final WebClient webClient;

  public IlpClient(@Qualifier("ilpWebClient") WebClient webClient) {
    this.webClient = webClient;
  }

  public List<Drone> fetchDrones() {
    return webClient.get().uri("/drones").retrieve().bodyToFlux(Drone.class).collectList().block();
  }

  public List<DronesForServicePoints> fetchDronesForServicePoints() {
    return webClient
        .get()
        .uri("/drones-for-service-points")
        .retrieve()
        .bodyToFlux(DronesForServicePoints.class)
        .collectList()
        .block();
  }

  public List<RestrictedArea> fetchRestrictedAreas() {
    return webClient
        .get()
        .uri("/restricted-areas")
        .retrieve()
        .bodyToFlux(RestrictedArea.class)
        .collectList()
        .block();
  }

  public List<ServicePoints> fetchServicePoints() {
    return webClient
        .get()
        .uri("/service-points")
        .retrieve()
        .bodyToFlux(ServicePoints.class)
        .collectList()
        .block();
  }
}

package uk.ac.ed.acp.cw2.web.inbound;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;
import uk.ac.ed.acp.cw2.domain.droneService.DroneMovement;
import uk.ac.ed.acp.cw2.domain.droneService.DroneService;
import uk.ac.ed.acp.cw2.domain.records.*;
import uk.ac.ed.acp.cw2.domain.records.pathAlgorithmRecords.CalcDeliveryPathResponse;

/**
 * Controller class that handles various HTTP endpoints for the application. Provides functionality
 * for serving the index page, retrieving a static UUID, and managing key-value pairs through POST
 * requests.
 */
@RestController()
public class DroneController {
  @Getter private final WebClient webClient;
  @Getter private final DroneService droneService;
  private final DroneMovement droneMovement;
  private static final Logger logger = LoggerFactory.getLogger(DroneController.class);

  public DroneController(
      DroneService droneService, WebClient webClient, DroneMovement droneMovement) {
    this.droneService = droneService;
    this.webClient = webClient;
    this.droneMovement = droneMovement;
  }

  @PostMapping(
      value = "/api/v1/calcDeliveryPathAsGeoJson",
      consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  public Map<String, Object> calcDeliveryPathAsGeoJson(
      @RequestBody @Valid List<MedDispatchRec> dispatches) {
    logger.info("The '/api/v1/calcDeliveryPathAsGeoJson' endpoint has been hit");
    CalcDeliveryPathResponse response = droneMovement.calcDeliveryPath(dispatches);
    System.out.println("Here is the response" + response);
    return droneService.findGeoJsonInformation(response);
  }
}

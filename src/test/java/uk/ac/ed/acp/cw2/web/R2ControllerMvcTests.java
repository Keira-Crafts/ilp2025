package uk.ac.ed.acp.cw2.web;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.reactive.function.client.WebClient;
import uk.ac.ed.acp.cw2.domain.droneService.DroneMovement;
import uk.ac.ed.acp.cw2.domain.droneService.DroneService;
import uk.ac.ed.acp.cw2.domain.records.pathAlgorithmRecords.CalcDeliveryPathResponse;
import uk.ac.ed.acp.cw2.persistence.InMemoryDroneRepository;
import uk.ac.ed.acp.cw2.web.inbound.DroneController;

@WebMvcTest(DroneController.class)
@TestPropertySource(properties = "ilp.service.url=http://localhost:8080")
class R2ControllerMvcTests {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private DroneService droneService;
  @MockitoBean private WebClient webClient;
  @MockitoBean private DroneMovement droneMovement;
  @MockitoBean private CalcDeliveryPathResponse calcDeliveryPathResponse;
  @MockitoBean private InMemoryDroneRepository inMemoryDroneRepository;
  private static final String CONTROLLER_ENDPOINT = "/api/v1/calcDeliveryPathAsGeoJson";

  @BeforeEach
  void resetMocks() {
    reset(droneMovement, droneService);
  }

  @Test
  void dispatch_whenCoolingAndHeatingBothTrue_returns400_or500DependingOnAdvice() throws Exception {
    String jsonPayload =
        """
                [
                  {
                    "id": 1,
                    "date": "2025-11-13",
                    "time": "10:00",
                    "requirements": { "capacity": 1.0, "cooling": true, "heating": true, "maxCost": 10.0 },
                    "delivery": { "lat": 55.942617, "lng": -3.192473 }
                  }
                ]
                """;

    mockMvc
        .perform(
            post(CONTROLLER_ENDPOINT).contentType(MediaType.APPLICATION_JSON).content(jsonPayload))
        .andExpect(status().isBadRequest());
  }

  @ParameterizedTest
  @MethodSource("missingRequiredFieldPayloads")
  void dispatch_whenRequiredFieldMissing_returns400(String caseName, String jsonPayload)
      throws Exception {
    mockMvc
        .perform(
            post(CONTROLLER_ENDPOINT).contentType(MediaType.APPLICATION_JSON).content(jsonPayload))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(droneMovement);
    verifyNoInteractions(droneService);
  }

  static Stream<Arguments> missingRequiredFieldPayloads() {
    return Stream.of(
        Arguments.of(
            "missing id",
            """
                        {
                          "date": "2025-11-13",
                          "time": "10:00",
                          "requirements": { "capacity": 1.0, "cooling": false, "heating": false, "maxCost": 10.0 },
                          "delivery": { "lat": 55.942617, "lng": -3.192473 }
                        }
                        """),
        Arguments.of(
            "missing requirements",
            """
                        {
                          "id": 1,
                          "date": "2025-11-13",
                          "time": "10:00",
                          "delivery": { "lat": 55.942617, "lng": -3.192473 }
                        }
                        """),
        Arguments.of(
            "missing delivery",
            """
                        {
                          "id": 1,
                          "date": "2025-11-13",
                          "time": "10:00",
                          "requirements": { "capacity": 1.0, "cooling": false, "heating": false, "maxCost": 10.0 }
                        }
                        """),
        Arguments.of(
            "missing requirements.capacity",
            """
                        {
                          "id": 1,
                          "date": "2025-11-13",
                          "time": "10:00",
                          "requirements": { "cooling": false, "heating": false, "maxCost": 10.0 },
                          "delivery": { "lat": 55.942617, "lng": -3.192473 }
                        }
                        """));
  }

  @ParameterizedTest
  @MethodSource("badTypePayloads")
  void dispatch_whenJsonTypesWrong_returns400(String caseName, String jsonPayload)
      throws Exception {
    mockMvc
        .perform(
            post(CONTROLLER_ENDPOINT).contentType(MediaType.APPLICATION_JSON).content(jsonPayload))
        .andExpect(status().isBadRequest());
  }

  static Stream<Arguments> badTypePayloads() {

    return Stream.of(
        Arguments.of(
            "id is string (should be integer)",
            """
                                    {
                                      "id": "abc",
                                      "date": "2025-11-13",
                                      "time": "10:00",
                                      "requirements": { "capacity": 1.0, "cooling": false, "heating": false, "maxCost": 10.0 },
                                      "delivery": { "lat": 55.942617, "lng": -3.192473 }
                                    }
                                    """),
        Arguments.of(
            "capacity is string (should be number)",
            """
                                    {
                                      "id": 1,
                                      "date": "2025-11-13",
                                      "time": "10:00",
                                      "requirements": { "capacity": "big", "cooling": false, "heating": false, "maxCost": 10.0 },
                                      "delivery": { "lat": 55.942617, "lng": -3.192473 }
                                    }
                                    """),
        Arguments.of(
            "delivery.lat is string (should be number)",
            """
                                    {
                                      "id": 1,
                                      "date": "2025-11-13",
                                      "time": "10:00",
                                      "requirements": { "capacity": 1.0, "cooling": false, "heating": false, "maxCost": 10.0 },
                                      "delivery": { "lat": "north", "lng": -3.192473 }
                                    }
                                    """),
        Arguments.of(
            "date wrong format (should be ISO yyyy-MM-dd)",
            """
                                    {
                                      "id": 1,
                                      "date": "13-11-2025",
                                      "time": "10:00",
                                      "requirements": { "capacity": 1.0, "cooling": false, "heating": false, "maxCost": 10.0 },
                                      "delivery": { "lat": 55.942617, "lng": -3.192473 }
                                    }
                                    """),
        Arguments.of(
            "time invalid (should be HH:mm or ISO time)",
            """
                                    {
                                      "id": 1,
                                      "date": "2025-11-13",
                                      "time": "25:99",
                                      "requirements": { "capacity": 1.0, "cooling": false, "heating": false, "maxCost": 10.0 },
                                      "delivery": { "lat": 55.942617, "lng": -3.192473 }
                                    }
                                    """),
        Arguments.of(
            "cooling is string (should be boolean)",
            """
                                    {
                                      "id": 1,
                                      "date": "2025-11-13",
                                      "time": "10:00",
                                      "requirements": { "capacity": 1.0, "cooling": "false", "heating": false, "maxCost": 10.0 },
                                      "delivery": { "lat": 55.942617, "lng": -3.192473 }
                                    }
                                    """));
  }

  @ParameterizedTest(name = "valid combo -> 200: {0}")
  @MethodSource("validDispatchComboPayloads")
  void dispatch_validCombinations_areAccepted(String caseName, String jsonPayload)
      throws Exception {

    var fakeResponse =
        mock(uk.ac.ed.acp.cw2.domain.records.pathAlgorithmRecords.CalcDeliveryPathResponse.class);
    when(droneMovement.calcDeliveryPath(any())).thenReturn(fakeResponse);
    when(droneService.findGeoJsonInformation(any()))
        .thenReturn(Map.of("type", "FeatureCollection"));

    mockMvc
        .perform(
            post(CONTROLLER_ENDPOINT).contentType(MediaType.APPLICATION_JSON).content(jsonPayload))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.type").value("FeatureCollection"));

    verify(droneMovement, times(1)).calcDeliveryPath(any());
    verify(droneService, times(1)).findGeoJsonInformation(any());
  }

  static Stream<Arguments> validDispatchComboPayloads() {
    return Stream.of(
        Arguments.of(
            "minimal valid (only required fields; optional omitted)",
            """
                        [
                          {
                            "id": 1,
                            "requirements": { "capacity": 1.0 },
                            "delivery": { "lat": 55.942617, "lng": -3.192473 }
                          }
                        ]
                        """),
        Arguments.of(
            "cooling omitted, heating omitted -> defaults false/false",
            """
                        [
                          {
                            "id": 2,
                            "requirements": { "capacity": 2.0, "maxCost": 25.0 },
                            "delivery": { "lat": 55.942617, "lng": -3.192473 }
                          }
                        ]
                        """),
        Arguments.of(
            "cooling true only (heating omitted)",
            """
                        [
                          {
                            "id": 3,
                            "date": "2025-11-13",
                            "time": "10:00",
                            "requirements": { "capacity": 2.5, "cooling": true },
                            "delivery": { "lat": 55.942617, "lng": -3.192473 }
                          }
                        ]
                        """),
        Arguments.of(
            "heating true only (cooling omitted)",
            """
                        [
                          {
                            "id": 4,
                            "requirements": { "capacity": 3.0, "heating": true },
                            "delivery": { "lat": 55.942617, "lng": -3.192473 }
                          }
                        ]
                        """),
        Arguments.of(
            "explicit false/false cooling/heating",
            """
                        [
                          {
                            "id": 5,
                            "requirements": { "capacity": 1.0, "cooling": false, "heating": false },
                            "delivery": { "lat": 55.942617, "lng": -3.192473 }
                          }
                        ]
                        """),
        Arguments.of(
            "maxCost omitted -> defaults (should still accept)",
            """
                        [
                          {
                            "id": 6,
                            "requirements": { "capacity": 1.0, "cooling": false, "heating": false },
                            "delivery": { "lat": 55.942617, "lng": -3.192473 }
                          }
                        ]
                        """),
        Arguments.of(
            "maxCost set to 0.0 -> defaults (should still accept)",
            """
                        [
                          {
                            "id": 7,
                            "requirements": { "capacity": 1.0, "cooling": false, "heating": false, "maxCost": 0.0 },
                            "delivery": { "lat": 55.942617, "lng": -3.192473 }
                          }
                        ]
                        """),
        Arguments.of(
            "date present, time omitted",
            """
                        [
                          {
                            "id": 8,
                            "date": "2025-11-13",
                            "requirements": { "capacity": 1.0 },
                            "delivery": { "lat": 55.942617, "lng": -3.192473 }
                          }
                        ]
                        """),
        Arguments.of(
            "time present, date omitted",
            """
                        [
                          {
                            "id": 9,
                            "time": "10:00",
                            "requirements": { "capacity": 1.0 },
                            "delivery": { "lat": 55.942617, "lng": -3.192473 }
                          }
                        ]
                        """),
        Arguments.of(
            "edge time 00:00 (valid LocalTime format)",
            """
                        [
                          {
                            "id": 10,
                            "date": "2025-11-13",
                            "time": "00:00",
                            "requirements": { "capacity": 1.0 },
                            "delivery": { "lat": 55.942617, "lng": -3.192473 }
                          }
                        ]
                        """),
        Arguments.of(
            "Position boundary lat/lng valid (-90,180)",
            """
                        [
                          {
                            "id": 11,
                            "requirements": { "capacity": 1.0 },
                            "delivery": { "lat": -90.0, "lng": 180.0 }
                          }
                        ]
                        """),
        Arguments.of(
            "multiple dispatches in one request (mix of valid variants)",
            """
                        [
                          {
                            "id": 12,
                            "requirements": { "capacity": 1.0, "cooling": true },
                            "delivery": { "lat": 55.942617, "lng": -3.192473 }
                          },
                          {
                            "id": 13,
                            "date": "2025-11-13",
                            "time": "23:59",
                            "requirements": { "capacity": 5.5, "heating": true, "maxCost": 999.99 },
                            "delivery": { "lat": 55.943000, "lng": -3.190000 }
                          }
                        ]
                        """));
  }
}

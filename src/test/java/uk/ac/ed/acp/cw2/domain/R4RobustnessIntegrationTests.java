package uk.ac.ed.acp.cw2.domain;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import uk.ac.ed.acp.cw2.web.outbound.IlpClient;

import java.util.List;

import static org.mockito.Mockito.when;

@SpringBootTest(properties = "ilp.startup-validation.enabled=false")
@AutoConfigureMockMvc
@TestPropertySource(properties = "ilp.service.url=http://localhost:8080")
class R4RobustnessIntegrationTests {

    private static final String ENDPOINT = "/api/v1/calcDeliveryPathAsGeoJson";

    @Autowired MockMvc mockMvc;

    @MockitoBean IlpClient ilpClient;

    @Test
    void returns_400_when_id_missing() throws Exception {
        // Mock ILP so controller can run if it gets that far
        when(ilpClient.fetchDrones()).thenReturn(TestFixtures.REAL_DRONES);
        when(ilpClient.fetchDronesForServicePoints()).thenReturn(TestFixtures.MOCK_SERVICE_POINTS);
        when(ilpClient.fetchServicePoints()).thenReturn(TestFixtures.MOCK_SERVICE_POINTS_LOCATIONS);
        when(ilpClient.fetchRestrictedAreas()).thenReturn(TestFixtures.MOCK_RESTRICTED_AREAS);

        String badJson = """
      [
        {
          "requirements": { "capacity": 1.0 },
          "delivery": { "lat": 55.94488, "lng": -3.18620 }
        }
      ]
      """;

        mockMvc.perform(
                        post(ENDPOINT)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(badJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returns_400_when_delivery_missing() throws Exception {
        when(ilpClient.fetchDrones()).thenReturn(TestFixtures.REAL_DRONES);
        when(ilpClient.fetchDronesForServicePoints()).thenReturn(TestFixtures.MOCK_SERVICE_POINTS);
        when(ilpClient.fetchServicePoints()).thenReturn(TestFixtures.MOCK_SERVICE_POINTS_LOCATIONS);
        when(ilpClient.fetchRestrictedAreas()).thenReturn(TestFixtures.MOCK_RESTRICTED_AREAS);

        String badJson = """
      [
        {
          "id": 1001,
          "requirements": { "capacity": 1.0 }
        }
      ]
      """;

        mockMvc.perform(
                        post(ENDPOINT)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(badJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returns_400_when_requirements_invalid_cooling_and_heating_true() throws Exception {
        when(ilpClient.fetchDrones()).thenReturn(TestFixtures.REAL_DRONES);
        when(ilpClient.fetchDronesForServicePoints()).thenReturn(TestFixtures.MOCK_SERVICE_POINTS);
        when(ilpClient.fetchServicePoints()).thenReturn(TestFixtures.MOCK_SERVICE_POINTS_LOCATIONS);
        when(ilpClient.fetchRestrictedAreas()).thenReturn(TestFixtures.MOCK_RESTRICTED_AREAS);

        String badJson = """
      [
        {
          "id": 1001,
          "requirements": { "capacity": 1.0, "cooling": true, "heating": true },
          "delivery": { "lat": 55.94488, "lng": -3.18620 }
        }
      ]
      """;

        // If your IllegalArgumentException mapper maps to 400 -> expect 400.
        // If not mapped and becomes server error -> expect 500.
        mockMvc.perform(
                        post(ENDPOINT)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(badJson))
                .andExpect(status().isBadRequest());
    }
    @Test
    void throws_when_no_assignment_possible() {
        when(ilpClient.fetchDrones()).thenReturn(TestFixtures.REAL_DRONES);
        when(ilpClient.fetchDronesForServicePoints()).thenReturn(List.of());
        when(ilpClient.fetchServicePoints()).thenReturn(TestFixtures.MOCK_SERVICE_POINTS_LOCATIONS);
        when(ilpClient.fetchRestrictedAreas()).thenReturn(TestFixtures.MOCK_RESTRICTED_AREAS);

        String body = """
    [
      {
        "id": 1001,
        "requirements": { "capacity": 1.0 },
        "delivery": { "lat": 55.94488, "lng": -3.18620 }
      }
    ]
    """;

        assertThatThrownBy(() ->
                mockMvc.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON).content(body))
                        .andReturn()
        )
                .hasRootCauseInstanceOf(IllegalStateException.class)
                .hasRootCauseMessage("Input did not result in a single-drone delivery path as required.");
    }

}
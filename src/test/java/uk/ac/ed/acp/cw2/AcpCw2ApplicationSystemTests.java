package uk.ac.ed.acp.cw2;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import uk.ac.ed.acp.cw2.domain.TestFixtures;
import uk.ac.ed.acp.cw2.web.outbound.IlpClient;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        classes = { uk.ac.ed.acp.cw2.Application.class, AcpCw2ApplicationSystemTests.TestConfig.class }
)
public class AcpCw2ApplicationSystemTests {

    @Autowired WebTestClient webTestClient;
    @BeforeEach
    void increaseTimeout() {
        webTestClient = webTestClient.mutate()
                .responseTimeout(java.time.Duration.ofSeconds(20))
                .build();
    }
    private static final String ENDPOINT = "/api/v1/calcDeliveryPathAsGeoJson";

    @Autowired
    org.springframework.core.env.Environment env;

    @Autowired
    @Qualifier("ilpEndpoint")
    String ilpEndpointBean;

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("ILP_ENDPOINT", () -> "https://example.com/api/");
    }

    @Test
    void ilpEndpointBean_comesFromEnvironmentVariable_whenPresent() {
        assertEquals("https://example.com/api/", env.getProperty("ILP_ENDPOINT"));
        assertEquals("https://example.com/api/", ilpEndpointBean);
    }

    @TestConfiguration
    static class TestConfig {

        @Bean
        @Primary
        IlpClient ilpClient() {
            IlpClient mock = Mockito.mock(IlpClient.class);

            when(mock.fetchDrones()).thenReturn(TestFixtures.REAL_DRONES);
            when(mock.fetchServicePoints()).thenReturn(TestFixtures.MOCK_SERVICE_POINTS_LOCATIONS);
            when(mock.fetchDronesForServicePoints()).thenReturn(TestFixtures.MOCK_SERVICE_POINTS);
            when(mock.fetchRestrictedAreas()).thenReturn(TestFixtures.MOCK_RESTRICTED_AREAS);

            return mock;
        }
    }


  // R2.S1: “accept a list of dispatches as an order”
    @Test
    void system_smoke_validRequest_returns200_andJson() {
        String validBody = """
      [
        {
          "id": 1,
          "requirements": { "capacity": 1.0 },
          "delivery": { "lat": 55.942617, "lng": -3.192473 }
        }
      ]
      """;

        webTestClient.post()
                .uri(ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(validBody)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON);
    }


    // R2.S2: “validate each dispatch … and return 400 for violations”
    @Test
    void system_invalidRequest_returns400() {
        String invalidBody = """
      [
        {
          "requirements": { "capacity": 1.0 },
          "delivery": { "lat": 55.942617, "lng": -3.192473 }
        }
      ]
      """;

        webTestClient.post()
                .uri(ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(invalidBody)
                .exchange()
                .expectStatus().isBadRequest();
    }
    @Test
    void r2_s2_missing_capacity_returns400() {
        String body = """
    [
      {
        "id": 1,
        "delivery": { "lat": 55.942617, "lng": -3.192473 }
      }
    ]
    """;

        webTestClient.post()
                .uri(ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void r2_s2_cooling_and_heating_true_returns400() {
        String body = """
    [
      {
        "id": 1,
        "requirements": { "capacity": 1.0, "cooling": true, "heating": true },
        "delivery": { "lat": 55.942617, "lng": -3.192473 }
      }
    ]
    """;

        webTestClient.post()
                .uri(ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()
                .expectStatus().isBadRequest();
    }
    // wrong json type... id string not integer
    @Test
    void r2_s2_wrong_json_type_returns400() {
        String body = """
    [
      {
        "id": "abc",
        "requirements": { "capacity": 1.0 },
        "delivery": { "lat": 55.942617, "lng": -3.192473 }
      }
    ]
    """;

        webTestClient.post()
                .uri(ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()
                .expectStatus().isBadRequest();
    }


}

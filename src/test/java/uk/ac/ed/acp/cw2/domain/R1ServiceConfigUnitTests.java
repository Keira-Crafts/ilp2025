package uk.ac.ed.acp.cw2.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;
import uk.ac.ed.acp.cw2.configuration.*;

class R1ServiceConfigUnitTests {

  @Test
  void ilpEndpoint_whenEnvVarPresent_returnsEnvValue() {
    Environment env = mock(Environment.class);
    when(env.getProperty("ILP_ENDPOINT")).thenReturn("https://example.com/api/");

    ServiceConfig config = new ServiceConfig(env);

    assertThat(config.ilpEndpoint()).isEqualTo("https://example.com/api/");
  }

  @Test
  void ilpEndpoint_whenEnvVarMissing_usesPropertyValue() {
    Environment env = mock(Environment.class);
    when(env.getProperty("ILP_ENDPOINT")).thenReturn(null);
    when(env.getProperty(
            "ilp.endpoint", "https://ilp-rest-2025-bvh6e9hschfagrgy.ukwest-01.azurewebsites.net/"))
        .thenReturn("https://property-value.example.com/");

    ServiceConfig config = new ServiceConfig(env);

    assertThat(config.ilpEndpoint()).isEqualTo("https://property-value.example.com/");
  }

  @Test
  void ilpEndpoint_whenEnvVarBlank_usesPropertyOrDefault() {
    Environment env = mock(Environment.class);
    when(env.getProperty("ILP_ENDPOINT")).thenReturn("   ");
    when(env.getProperty(
            "ilp.endpoint", "https://ilp-rest-2025-bvh6e9hschfagrgy.ukwest-01.azurewebsites.net/"))
        .thenReturn("https://ilp-rest-2025-bvh6e9hschfagrgy.ukwest-01.azurewebsites.net/");

    ServiceConfig config = new ServiceConfig(env);

    assertThat(config.ilpEndpoint())
        .isEqualTo("https://ilp-rest-2025-bvh6e9hschfagrgy.ukwest-01.azurewebsites.net/");
  }
}

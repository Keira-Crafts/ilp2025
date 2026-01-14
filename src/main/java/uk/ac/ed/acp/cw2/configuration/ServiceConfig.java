package uk.ac.ed.acp.cw2.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.reactive.function.client.WebClient;

/*
This class acts as the application's configuration bridge.
It abstracts away where configuration values come from
(environment variables, application.yml, or defaults)
and exposes them as Spring beans.

Other components can simply inject these beans and access
configuration values in a consistent, centralized way.
*/

@Configuration
@EnableScheduling
public class ServiceConfig {
  private final Environment environment;

  public ServiceConfig(Environment environment) {
    this.environment = environment;
  }

  @Bean
  public WebClient webClient(Environment environment) {
    String baseUrl =
        environment.getProperty(
            "app.base-url", "http://localhost:8080" // fallback if config is missing
            );

    return WebClient.builder().baseUrl(baseUrl).build();
  }

  @Bean
  public String ilpEndpoint() {
    // Check environment variable first
    String fromEnv = environment.getProperty("ILP_ENDPOINT");
    if (fromEnv != null && !fromEnv.isBlank()) {
      System.out.println("ENV ilp endpoint is: " + fromEnv);
      return fromEnv;
    }

    // Fallback to application.yml property
    return environment.getProperty(
        "ilp.endpoint", "https://ilp-rest-2025-bvh6e9hschfagrgy.ukwest-01.azurewebsites.net/");
  }

  @Bean(name = "ilpWebClient")
  public WebClient ilpWebClient(String ilpEndpoint) {
    return WebClient.builder().baseUrl(ilpEndpoint).build();
  }
}

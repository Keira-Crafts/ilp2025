package uk.ac.ed.acp.cw2.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import uk.ac.ed.acp.cw2.web.outbound.IlpClient;
import uk.ac.ed.acp.cw2.web.outbound.IlpStartupValidator;

class R4IlpEmptyDataIntegrationTests {

    private final ApplicationContextRunner runner =
            new ApplicationContextRunner()
                    .withUserConfiguration(EmptyIlpConfig.class, IlpStartupValidator.class);


    @Test
    void app_stops_if_ilp_returns_no_data() {
        runner.run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure())
                    .isNotNull()
                    .hasRootCauseInstanceOf(IllegalStateException.class);
        });
    }

    @Configuration
    static class EmptyIlpConfig {
        @Bean
        @Primary
        IlpClient ilpClient() {
            IlpClient mock = Mockito.mock(IlpClient.class);

            Mockito.when(mock.fetchDrones()).thenReturn(List.of());
            Mockito.when(mock.fetchServicePoints()).thenReturn(List.of());
            Mockito.when(mock.fetchDronesForServicePoints()).thenReturn(List.of());
            Mockito.when(mock.fetchRestrictedAreas()).thenReturn(List.of());

            return mock;
        }
    }
}

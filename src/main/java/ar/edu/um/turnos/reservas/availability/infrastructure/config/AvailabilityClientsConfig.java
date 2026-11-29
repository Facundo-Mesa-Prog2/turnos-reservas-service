package ar.edu.um.turnos.reservas.availability.infrastructure.config;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class AvailabilityClientsConfig {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(5);

    /** Hora oficial del sistema de turnos: define que es "hoy" y que slots ya pasaron. */
    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("America/Argentina/Buenos_Aires"));
    }

    /** Cliente hacia la catedra: siempre con el JWT tecnico de la cuenta del proyecto. */
    @Bean
    public RestClient catedraRestClient(
        RestClient.Builder builder,
        @Value("${catedra.base-url}") String baseUrl,
        @Value("${catedra.jwt}") String jwt
    ) {
        return builder
            .baseUrl(baseUrl)
            .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)
            .requestFactory(requestFactoryWithTimeouts())
            .build();
    }

    /** Cliente hacia el servicio de catalogo: el JWT del usuario se agrega en cada pedido. */
    @Bean
    public RestClient catalogoRestClient(RestClient.Builder builder, @Value("${catalogo.base-url}") String baseUrl) {
        return builder.baseUrl(baseUrl).requestFactory(requestFactoryWithTimeouts()).build();
    }

    /** Sin timeouts, un sistema externo colgado dejaria colgado tambien este servicio. */
    private SimpleClientHttpRequestFactory requestFactoryWithTimeouts() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(CONNECT_TIMEOUT);
        factory.setReadTimeout(READ_TIMEOUT);
        return factory;
    }
}

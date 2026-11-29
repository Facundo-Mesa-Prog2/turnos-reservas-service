package ar.edu.um.turnos.reservas.availability.infrastructure.catalogo.adapter;

import ar.edu.um.turnos.reservas.availability.application.exception.ExternalServiceUnavailableException;
import ar.edu.um.turnos.reservas.availability.domain.model.ScheduleBlock;
import ar.edu.um.turnos.reservas.availability.domain.ports.out.ProfessionalSchedulePort;
import ar.edu.um.turnos.reservas.availability.infrastructure.catalogo.dto.WeeklyScheduleDto;
import ar.edu.um.turnos.reservas.availability.infrastructure.catalogo.mapper.CatalogoScheduleMapper;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Consulta la agenda al servicio de catalogo propagando el JWT del usuario que hizo el pedido:
 * el catalogo valida la misma identidad, sin crear credenciales nuevas entre servicios.
 */
@Component
@RequiredArgsConstructor
public class CatalogoProfessionalScheduleAdapter implements ProfessionalSchedulePort {

    private final RestClient catalogoRestClient;
    private final CatalogoScheduleMapper mapper;

    @Override
    public Optional<List<ScheduleBlock>> findSchedule(Long professionalId) {
        try {
            WeeklyScheduleDto[] body = catalogoRestClient
                .get()
                .uri("/api/professionals/{id}/schedule", professionalId)
                .headers(headers -> headers.setBearerAuth(currentUserToken()))
                .retrieve()
                .body(WeeklyScheduleDto[].class);
            return Optional.of(body == null ? List.of() : Arrays.stream(body).map(mapper::toDomain).toList());
        } catch (HttpClientErrorException.NotFound notFound) {
            return Optional.empty();
        } catch (RestClientException error) {
            throw new ExternalServiceUnavailableException("el servicio de catalogo", error);
        }
    }

    private String currentUserToken() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            return jwtAuthentication.getToken().getTokenValue();
        }
        throw new IllegalStateException("No hay un JWT de usuario para propagar al catalogo");
    }
}

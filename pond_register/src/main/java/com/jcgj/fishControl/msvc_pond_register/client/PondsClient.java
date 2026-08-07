package com.jcgj.fishControl.msvc_pond_register.client;

import com.jcgj.fishControl.msvc_pond_register.client.dto.PondResponseDto;
import com.jcgj.fishControl.msvc_pond_register.exception.InvalidMortalityException;
import com.jcgj.fishControl.msvc_pond_register.exception.PondNotFoundException;
import com.jcgj.fishControl.msvc_pond_register.exception.PondsServiceUnavailableException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class PondsClient {

    private final RestClient pondsRestClient;

    public PondResponseDto getPond(Long pondId) {
        try {
            return pondsRestClient.get()
                    .uri("/api/ponds/{id}", pondId)
                    .header("Authorization", "Bearer " + getToken())
                    .retrieve()
                    .body(PondResponseDto.class);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new PondNotFoundException("El estanque con ID " + pondId + " no existe");
            }
            log.error("Error HTTP al consultar estanque ID={}: {}", pondId, e.getMessage());
            throw new PondsServiceUnavailableException("No se pudo comunicar con el servicio de estanques");
        } catch (Exception e) {
            log.error("Error al consultar estanque ID={} en msvc-ponds: {}", pondId, e.getMessage());
            throw new PondsServiceUnavailableException("No se pudo comunicar con el servicio de estanques");
        }
    }

    public List<PondResponseDto> getPondsByBatch(Long batchId) {
        try {
            return pondsRestClient.get()
                    .uri("/api/ponds/batch/{batchId}", batchId)
                    .header("Authorization", "Bearer " + getToken())
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<PondResponseDto>>() {});
        } catch (HttpClientErrorException e) {
            log.error("Error HTTP al consultar estanques por lote ID={}: {}", batchId, e.getMessage());
            throw new PondsServiceUnavailableException("No se pudo comunicar con el servicio de estanques");
        } catch (Exception e) {
            log.error("Error al consultar estanques por lote ID={}: {}", batchId, e.getMessage());
            throw new PondsServiceUnavailableException("No se pudo comunicar con el servicio de estanques");
        }
    }

    public void reportMortality(Long pondId, Integer deadCount) {
        try {
            pondsRestClient.post()
                    .uri("/api/ponds/{id}/mortality", pondId)
                    .header("Authorization", "Bearer " + getToken())
                    .body(Map.of("deadCount", deadCount))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Mortalidad notificada a msvc-ponds para estanque ID={}: -{}", pondId, deadCount);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.UNPROCESSABLE_ENTITY) {
                throw new InvalidMortalityException(
                        "La mortalidad registrada supera los animales vivos en el estanque");
            }
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new PondNotFoundException("El estanque con ID " + pondId + " no existe");
            }
            log.error("Error HTTP al notificar mortalidad a msvc-ponds: {}", e.getMessage());
            throw new PondsServiceUnavailableException("No se pudo comunicar con el servicio de estanques");
        } catch (Exception e) {
            log.error("Error al notificar mortalidad a msvc-ponds: {}", e.getMessage());
            throw new PondsServiceUnavailableException("No se pudo comunicar con el servicio de estanques");
        }
    }

    private String getToken() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            return jwt.getTokenValue();
        }
        return "";
    }
}

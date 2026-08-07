package com.jcgj.fishControl.msvc_ponds.client;

import com.jcgj.fishControl.msvc_ponds.exception.InvalidTransferException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class BatchesClient {

    private final RestClient batchesRestClient;

    public boolean existsBatch(Long batchId) {
        try {
            batchesRestClient.get()
                    .uri("/api/batches/{id}", batchId)
                    .header("Authorization", "Bearer " + getToken())
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                return false;
            }
            log.error("Error HTTP al verificar lote ID={}: {}", batchId, e.getMessage());
            throw new BatchesServiceException("El servicio msvc-batches no está disponible. Intenta más tarde.");
        } catch (Exception e) {
            log.error("Error al verificar lote ID={} en msvc-batches: {}", batchId, e.getMessage());
            throw new BatchesServiceException("El servicio msvc-batches no está disponible. Intenta más tarde.");
        }
    }

    public Integer getBatchCurrentAnimalCount(Long batchId) {
        try {
            var response = batchesRestClient.get()
                    .uri("/api/batches/{id}", batchId)
                    .header("Authorization", "Bearer " + getToken())
                    .retrieve()
                    .toEntity(Map.class);
            Map<String, Object> body = response.getBody();
            if (body != null && body.containsKey("currentAnimalCount")) {
                return (Integer) body.get("currentAnimalCount");
            }
            return null;
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                return null;
            }
            log.error("Error HTTP al obtener lote ID={}: {}", batchId, e.getMessage());
            throw new BatchesServiceException("El servicio msvc-batches no está disponible. Intenta más tarde.");
        } catch (Exception e) {
            log.error("Error al obtener lote ID={} en msvc-batches: {}", batchId, e.getMessage());
            throw new BatchesServiceException("El servicio msvc-batches no está disponible. Intenta más tarde.");
        }
    }

    public void applyMortality(Long batchId, Integer deadCount) {
        try {
            batchesRestClient.patch()
                    .uri("/api/batches/{id}/mortality", batchId)
                    .header("Authorization", "Bearer " + getToken())
                    .body(Map.of("deadCount", deadCount))
                    .retrieve()
                    .onStatus(HttpStatus.UNPROCESSABLE_ENTITY::equals, (req, res) -> {
                        throw new InvalidTransferException(
                                "msvc-batches rechazó la mortalidad: el lote no tiene suficientes animales.");
                    })
                    .toBodilessEntity();
            log.info("Mortalidad notificada a msvc-batches para lote ID={}: -{}", batchId, deadCount);
        } catch (InvalidTransferException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error al notificar mortalidad a msvc-batches para lote ID={}: {}", batchId, e.getMessage());
            throw new BatchesServiceException("El servicio msvc-batches no está disponible. Intenta más tarde.");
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

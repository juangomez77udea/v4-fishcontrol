package com.jcgj.fishControl.msvc_pond_register.client;

import com.jcgj.fishControl.msvc_pond_register.client.dto.PondResponseDto;
import com.jcgj.fishControl.msvc_pond_register.exception.PondNotFoundException;
import com.jcgj.fishControl.msvc_pond_register.exception.PondsServiceUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PondsClientTest {

    @Mock
    private RestClient pondsRestClient;

    @Mock
    private RestClient.RequestHeadersUriSpec requestHeadersUriSpec;

    @Mock
    private RestClient.RequestHeadersSpec requestHeadersSpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    @Mock
    private SecurityContext securityContext;

    @Mock
    private Authentication authentication;

    @Mock
    private Jwt jwt;

    private PondsClient pondsClient;

    @BeforeEach
    void setUp() {
        pondsClient = new PondsClient(pondsRestClient);
        SecurityContextHolder.setContext(securityContext);
    }

    @Test
    void getPond_200() {
        PondResponseDto expected = PondResponseDto.builder()
                .id(1L)
                .pondType("ALEVINAJE")
                .status("OCCUPIED")
                .animalCount(400)
                .build();

        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(jwt);
        when(jwt.getTokenValue()).thenReturn("test-token");
        when(pondsRestClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri("/api/ponds/{id}", 1L)).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.header("Authorization", "Bearer test-token")).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(PondResponseDto.class)).thenReturn(expected);

        PondResponseDto result = pondsClient.getPond(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getPondType()).isEqualTo("ALEVINAJE");
    }

    @Test
    void getPond_404() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(jwt);
        when(jwt.getTokenValue()).thenReturn("test-token");
        when(pondsRestClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri("/api/ponds/{id}", 999L)).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.header("Authorization", "Bearer test-token")).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(PondResponseDto.class))
                .thenThrow(HttpClientErrorException.NotFound.create("Not Found",
                        org.springframework.http.HttpStatus.NOT_FOUND, org.springframework.http.HttpStatus.NOT_FOUND.getReasonPhrase(),
                        null, null, null));

        assertThatThrownBy(() -> pondsClient.getPond(999L))
                .isInstanceOf(PondNotFoundException.class)
                .hasMessage("El estanque con ID 999 no existe");
    }

    @Test
    void getPond_networkError() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(jwt);
        when(jwt.getTokenValue()).thenReturn("test-token");
        when(pondsRestClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri("/api/ponds/{id}", 1L)).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.header("Authorization", "Bearer test-token")).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenThrow(new RuntimeException("Connection refused"));

        assertThatThrownBy(() -> pondsClient.getPond(1L))
                .isInstanceOf(PondsServiceUnavailableException.class)
                .hasMessage("No se pudo comunicar con el servicio de estanques");
    }

    @Test
    void jwtPropagated() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(jwt);
        when(jwt.getTokenValue()).thenReturn("my-jwt-token");
        when(pondsRestClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri("/api/ponds/{id}", 1L)).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.header("Authorization", "Bearer my-jwt-token")).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(PondResponseDto.class)).thenReturn(new PondResponseDto());

        pondsClient.getPond(1L);

        verify(requestHeadersSpec).header("Authorization", "Bearer my-jwt-token");
    }
}

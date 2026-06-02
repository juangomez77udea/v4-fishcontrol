package com.jcgj.fishControl.msvc_user.util;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class AuthUtils {

    /**
     * Extrae el claim 'sub' del JWT del usuario autenticado.
     * Este valor corresponde al auth0Id (ej: "auth0|xxxxxxxxxxxxxxxx").
     */
    public String getAuth0Id() {
        JwtAuthenticationToken authentication =
                (JwtAuthenticationToken) SecurityContextHolder.getContext().getAuthentication();

        Jwt jwt = (Jwt) authentication.getPrincipal();
        String sub = jwt.getSubject();

        if (sub == null || sub.isBlank()) {
            throw new IllegalStateException(
                    "El token JWT no contiene el claim 'sub' requerido.");
        }

        return sub;
    }

    /**
     * Extrae un claim específico del JWT como String.
     */
    public String getClaim(String claimName) {
        JwtAuthenticationToken authentication =
                (JwtAuthenticationToken) SecurityContextHolder.getContext().getAuthentication();

        Jwt jwt = (Jwt) authentication.getPrincipal();
        return jwt.getClaimAsString(claimName);
    }
}
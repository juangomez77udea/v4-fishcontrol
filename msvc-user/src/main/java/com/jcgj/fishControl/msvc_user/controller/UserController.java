package com.jcgj.fishControl.msvc_user.controller;

import com.jcgj.fishControl.msvc_user.dto.request.SyncUserRequest;
import com.jcgj.fishControl.msvc_user.dto.request.UpdateUserRequest;
import com.jcgj.fishControl.msvc_user.dto.response.UserResponse;
import com.jcgj.fishControl.msvc_user.service.UserService;
import com.jcgj.fishControl.msvc_user.util.AuthUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final AuthUtils authUtils;

    /**
     * HU-01 — Sincroniza el usuario autenticado con la BD local.
     * El body puede venir del frontend o construirse desde los claims del token.
     * Se exige JWT válido (cualquier usuario autenticado puede llamarlo).
     */
    @PostMapping("/sync")
    public ResponseEntity<UserResponse> syncUser(
            @Valid @RequestBody SyncUserRequest request) {

        // Seguridad extra: el auth0Id del body debe coincidir con el sub del token.
        String tokenAuth0Id = authUtils.getAuth0Id();
        if (!tokenAuth0Id.equals(request.getAuth0Id())) {
            return ResponseEntity.status(403).build();
        }

        UserResponse response = userService.syncUser(request);
        return ResponseEntity.ok(response);
    }

    /**
     * HU-02 — Retorna el perfil del usuario autenticado.
     * Pendiente de implementación completa.
     */
    @GetMapping("/me")
    public ResponseEntity<UserResponse> getMe() {
        String auth0Id = authUtils.getAuth0Id();
        UserResponse response = userService.getAuthenticatedUser(auth0Id);
        return ResponseEntity.ok(response);
    }

    /**
     * HU-03 — Actualiza datos editables del perfil propio.
     * Pendiente de implementación completa.
     */
    @PutMapping("/me")
    public ResponseEntity<UserResponse> updateMe(
            @Valid @RequestBody UpdateUserRequest request) {
        String auth0Id = authUtils.getAuth0Id();
        UserResponse response = userService.updateProfile(auth0Id, request);
        return ResponseEntity.ok(response);
    }
}
package com.jcgj.fishControl.msvc_user.controller;

import com.jcgj.fishControl.msvc_user.dto.request.UpdateRolesRequest;
import com.jcgj.fishControl.msvc_user.dto.response.PagedUsersResponse;
import com.jcgj.fishControl.msvc_user.dto.response.UserResponse;
import com.jcgj.fishControl.msvc_user.service.UserService;
import com.jcgj.fishControl.msvc_user.util.AuthUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;
    private final AuthUtils authUtils;

    /**
     * HU-05 — Lista paginada de usuarios. Solo ADMIN.
     * Pendiente de implementación completa.
     */
    @GetMapping
    public ResponseEntity<PagedUsersResponse> listUsers(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sort) {

        size = Math.min(size, 100); // tamaño máximo permitido
        Pageable pageable = PageRequest.of(page, size, Sort.by(sort));
        PagedUsersResponse response = userService.listUsers(email, role, pageable);
        return ResponseEntity.ok(response);
    }

    /**
     * HU-04 — Consulta roles de un usuario. Solo ADMIN.
     * Pendiente de implementación completa.
     */

@GetMapping("/{id}/roles")
public ResponseEntity<List<String>> getRoles(@PathVariable("id") Long id) {
    try {
        log.info("Consultando roles del usuario con id: {}", id);
        List<String> roles = userService.getRoles(id);
        return ResponseEntity.ok(roles);
    } catch (Exception e) {
        log.error("Error en getRoles: ", e);
        throw e;
    }
}

    /**
     * HU-04 — Asigna roles a un usuario. Solo ADMIN.
     * Pendiente de implementación completa.
     */
    @PutMapping("/{id}/roles")
    public ResponseEntity<UserResponse> updateRoles(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateRolesRequest request) {

        String requestingAuth0Id = authUtils.getAuth0Id();
        UserResponse response = userService.updateRoles(id, request, requestingAuth0Id);
        return ResponseEntity.ok(response);
    }
}
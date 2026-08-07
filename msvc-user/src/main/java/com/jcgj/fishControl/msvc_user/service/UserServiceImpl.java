package com.jcgj.fishControl.msvc_user.service;

import com.jcgj.fishControl.msvc_user.dto.request.SyncUserRequest;
import com.jcgj.fishControl.msvc_user.dto.request.UpdateRolesRequest;
import com.jcgj.fishControl.msvc_user.dto.request.UpdateUserRequest;
import com.jcgj.fishControl.msvc_user.dto.response.PagedUsersResponse;
import com.jcgj.fishControl.msvc_user.dto.response.UserResponse;
import com.jcgj.fishControl.msvc_user.entity.User;
import com.jcgj.fishControl.msvc_user.exception.ForbiddenOperationException;
import com.jcgj.fishControl.msvc_user.exception.InvalidRoleException;
import com.jcgj.fishControl.msvc_user.exception.UserNotFoundException;
import com.jcgj.fishControl.msvc_user.mapper.UserMapper;
import com.jcgj.fishControl.msvc_user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    // ── HU-01: Sincronización Just-In-Time desde Auth0 ────────────────────────

    /**
     * Si el usuario no existe por auth0Id → se crea un registro nuevo.
     * Si ya existe → se actualiza email y nombre si difieren.
     * En ambos casos retorna el UserResponse actualizado.
     */
    @Override
    @Transactional
    public UserResponse syncUser(SyncUserRequest request) {
        log.info("Sincronizando usuario con auth0Id: {}", request.getAuth0Id());

        User user = userRepository.findByAuth0Id(request.getAuth0Id())
                .map(existing -> updateIfChanged(existing, request))
                .orElseGet(() ->
                        userRepository.findByEmail(request.getEmail())
                                .map(existing -> {
                                    log.debug("auth0Id cambiado para {}: actualizando de {} a {}",
                                            request.getEmail(), existing.getAuth0Id(), request.getAuth0Id());
                                    existing.setAuth0Id(request.getAuth0Id());
                                    return updateIfChanged(existing, request);
                                })
                                .orElseGet(() -> createUser(request))
                );

        return userMapper.toResponse(user);
    }

    /**
     * Actualiza email y nombre del usuario si han cambiado en Auth0.
     */
    private User updateIfChanged(User existing, SyncUserRequest request) {
        boolean changed = false;

        if (!existing.getEmail().equals(request.getEmail())) {
            log.debug("Actualizando email del usuario {}", existing.getAuth0Id());
            existing.setEmail(request.getEmail());
            changed = true;
        }

        if (!existing.getName().equals(request.getName())) {
            log.debug("Actualizando nombre del usuario {}", existing.getAuth0Id());
            existing.setName(request.getName());
            changed = true;
        }

        if (changed) {
            return userRepository.save(existing);
        }

        return existing;
    }

    /**
     * Crea un nuevo registro de usuario en PostgreSQL a partir de los datos de Auth0.
     * Los roles se inicializan vacíos; se asignarán después mediante HU-04.
     */
    private User createUser(SyncUserRequest request) {
        log.info("Creando nuevo usuario local para auth0Id: {}", request.getAuth0Id());

        User newUser = User.builder()
                .auth0Id(request.getAuth0Id())
                .email(request.getEmail())
                .name(request.getName())
                .roles(new String[]{})
                .active(true)
                .build();

        return userRepository.save(newUser);
    }

// ── HU-02: Consulta perfil del usuario autenticado ────────────────────────

    @Override
    public UserResponse getAuthenticatedUser(String auth0Id) {
        log.info("Consultando perfil del usuario con auth0Id: {}", auth0Id);
        User user = userRepository.findByAuth0Id(auth0Id)
                .orElseThrow(() -> new UserNotFoundException("auth0Id", auth0Id));
        return userMapper.toResponse(user);
    }

// ── HU-03: Actualización de perfil propio ────────────────────────────────

    /**
     * Actualiza los campos editables del perfil (name, phone).
     * El auth0Id y email son inmutables desde este endpoint.
     * El campo updatedAt se actualiza automáticamente via @UpdateTimestamp.
     * Si phone es null, el teléfono existente no se sobreescribe.
     */
    @Override
    @Transactional
    public UserResponse updateProfile(String auth0Id, UpdateUserRequest request) {
        log.info("Actualizando perfil del usuario con auth0Id: {}", auth0Id);

        User user = userRepository.findByAuth0Id(auth0Id)
                .orElseThrow(() -> new UserNotFoundException("auth0Id", auth0Id));

        // name es obligatorio (@NotBlank garantizado por @Valid en el controller)
        user.setName(request.getName());

        // phone es opcional: null → no modifica; valor válido → actualiza
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone());
        }

        return userMapper.toResponse(userRepository.save(user));
    }
    // ── HU-04: Consulta y asignación de roles (solo ADMIN) ───────────────────

    private static final Set<String> ALLOWED_ROLES = Set.of("admin", "user");

    @Override
    public List<String> getRoles(Long userId) {
        log.info("Consultando roles del usuario con id: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        String[] roles = user.getRoles();
        return (roles == null) ? List.of() : Arrays.asList(roles);
    }

    @Override
    @Transactional
    public UserResponse updateRoles(Long userId, UpdateRolesRequest request,
                                    String requestingAuth0Id) {
        log.info("Actualizando roles del usuario {} por admin {}", userId, requestingAuth0Id);

        // 1. Verificar que el usuario destino existe
        User targetUser = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        // 2. Validar que todos los roles estén en el conjunto permitido
        for (String role : request.getRoles()) {
            if (!ALLOWED_ROLES.contains(role)) {
                throw new InvalidRoleException(role);
            }
        }

        // 3. Protección: el admin no puede quitarse su propio rol ADMIN
        User requestingAdmin = userRepository.findByAuth0Id(requestingAuth0Id)
                .orElseThrow(() -> new UserNotFoundException("auth0Id", requestingAuth0Id));
        if (requestingAdmin.getId().equals(targetUser.getId())
                && !request.getRoles().contains("admin")) {
            throw new ForbiddenOperationException(
                    "Un administrador no puede eliminar su propio rol ADMIN");
        }

        // 4. Aplicar cambios — updatedAt se actualiza automáticamente vía @UpdateTimestamp
        targetUser.setRoles(request.getRoles().toArray(String[]::new));
        return userMapper.toResponse(userRepository.save(targetUser));
    }

    // ── HU-05: stub ───────────────────────────────────────────────────────────

    @Override
    public PagedUsersResponse listUsers(String email, String role, Pageable pageable) {
        log.info("Listando usuarios — email={}, role={}, page={}, size={}",
                email, role, pageable.getPageNumber(), pageable.getPageSize());

        org.springframework.data.domain.Page<User> page =
                userRepository.findByFilters(
                        (email != null && !email.isBlank()) ? email : null,
                        (role  != null && !role.isBlank())  ? role  : null,
                        pageable);

        java.util.List<UserResponse> content = page.getContent().stream()
                .map(userMapper::toResponse)
                .toList();

        return PagedUsersResponse.builder()
                .content(content)
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }
}
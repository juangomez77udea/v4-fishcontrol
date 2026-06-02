package com.jcgj.fishControl.msvc_user.service;

import com.jcgj.fishControl.msvc_user.dto.request.UpdateRolesRequest;
import com.jcgj.fishControl.msvc_user.dto.response.UserResponse;
import com.jcgj.fishControl.msvc_user.entity.User;
import com.jcgj.fishControl.msvc_user.exception.ForbiddenOperationException;
import com.jcgj.fishControl.msvc_user.exception.InvalidRoleException;
import com.jcgj.fishControl.msvc_user.exception.UserNotFoundException;
import com.jcgj.fishControl.msvc_user.mapper.UserMapper;
import com.jcgj.fishControl.msvc_user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("HU-04 — Roles (admin)")
class UserServiceRolesTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserServiceImpl userService;

    private static final Long   ADMIN_ID       = 1L;
    private static final String ADMIN_AUTH0_ID = "auth0|admin123";
    private static final Long   TARGET_ID      = 2L;

    private User adminUser;
    private User targetUser;

    @BeforeEach
    void setUp() {
        adminUser  = buildUser(ADMIN_ID,  ADMIN_AUTH0_ID,   "admin@example.com",  "Admin User",   new String[]{"admin"});
        targetUser = buildUser(TARGET_ID, "auth0|target456", "target@example.com", "Target User",  new String[]{"user"});
    }

    // ── getRoles ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("getRoles — usuario existe — retorna lista de roles correcta")
    void getRoles_userExists_returnsRolesList() {
        when(userRepository.findById(TARGET_ID)).thenReturn(Optional.of(targetUser));

        List<String> result = userService.getRoles(TARGET_ID);

        assertThat(result).containsExactly("user");
        verify(userRepository, times(1)).findById(TARGET_ID);
        verify(userMapper, never()).toResponse(any());
    }

    @Test
    @DisplayName("getRoles — usuario no existe — lanza UserNotFoundException")
    void getRoles_userNotFound_throwsUserNotFoundException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getRoles(99L))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining("99");

        verify(userMapper, never()).toResponse(any());
    }

    // ── updateRoles ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("updateRoles — roles válidos en usuario diferente — actualiza y retorna UserResponse")
    void updateRoles_validRoles_updatesAndReturnsUserResponse() {
        UpdateRolesRequest request = new UpdateRolesRequest(List.of("user"));
        User savedUser = buildUser(TARGET_ID, "auth0|target456", "target@example.com", "Target User", new String[]{"user"});
        UserResponse expectedResponse = buildResponse(savedUser);

        when(userRepository.findById(TARGET_ID)).thenReturn(Optional.of(targetUser));
        when(userRepository.findByAuth0Id(ADMIN_AUTH0_ID)).thenReturn(Optional.of(adminUser));
        when(userRepository.save(targetUser)).thenReturn(savedUser);
        when(userMapper.toResponse(savedUser)).thenReturn(expectedResponse);

        UserResponse result = userService.updateRoles(TARGET_ID, request, ADMIN_AUTH0_ID);

        // Criterio: 200 OK con UserResponse actualizado
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(TARGET_ID);
        verify(userRepository, times(1)).save(targetUser);
    }

    @Test
    @DisplayName("updateRoles — usuario destino no existe — lanza UserNotFoundException — save no llamado")
    void updateRoles_targetUserNotFound_throwsUserNotFoundException() {
        UpdateRolesRequest request = new UpdateRolesRequest(List.of("user"));
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        // Criterio de rechazo: 404 si el userId no existe
        assertThatThrownBy(() -> userService.updateRoles(99L, request, ADMIN_AUTH0_ID))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining("99");

        verify(userRepository, never()).save(any());
        verify(userMapper, never()).toResponse(any());
    }

    @Test
    @DisplayName("updateRoles — rol no permitido — lanza InvalidRoleException con el rol inválido")
    void updateRoles_invalidRole_throwsInvalidRoleException() {
        // Criterio de rechazo: no se asignan roles no definidos en el sistema
        UpdateRolesRequest request = new UpdateRolesRequest(List.of("superadmin"));
        when(userRepository.findById(TARGET_ID)).thenReturn(Optional.of(targetUser));

        assertThatThrownBy(() -> userService.updateRoles(TARGET_ID, request, ADMIN_AUTH0_ID))
                .isInstanceOf(InvalidRoleException.class)
                .hasMessageContaining("superadmin");

        // No se persiste nada si hay un rol inválido
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateRoles — admin elimina su propio rol ADMIN — lanza ForbiddenOperationException")
    void updateRoles_adminRemovesOwnAdminRole_throwsForbiddenOperationException() {
        // Criterio de rechazo: el admin autenticado no puede quitarse su propio rol ADMIN
        UpdateRolesRequest request = new UpdateRolesRequest(List.of("user")); // sin "admin"

        when(userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(adminUser));
        when(userRepository.findByAuth0Id(ADMIN_AUTH0_ID)).thenReturn(Optional.of(adminUser));

        assertThatThrownBy(() -> userService.updateRoles(ADMIN_ID, request, ADMIN_AUTH0_ID))
                .isInstanceOf(ForbiddenOperationException.class)
                .hasMessageContaining("ADMIN");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateRoles — admin actualiza otro usuario sin dar admin — no lanza excepción")
    void updateRoles_adminUpdatesOtherUser_success() {
        // El admin actualiza a OTRO usuario (id diferente) sin incluirle "admin" — debe ser válido
        UpdateRolesRequest request = new UpdateRolesRequest(List.of("user"));
        User savedUser = buildUser(TARGET_ID, "auth0|target456", "target@example.com", "Target User", new String[]{"user"});

        when(userRepository.findById(TARGET_ID)).thenReturn(Optional.of(targetUser));
        when(userRepository.findByAuth0Id(ADMIN_AUTH0_ID)).thenReturn(Optional.of(adminUser));
        when(userRepository.save(targetUser)).thenReturn(savedUser);
        when(userMapper.toResponse(savedUser)).thenReturn(buildResponse(savedUser));

        // No debe lanzar ForbiddenOperationException porque son usuarios distintos
        UserResponse result = userService.updateRoles(TARGET_ID, request, ADMIN_AUTH0_ID);
        assertThat(result).isNotNull();
    }

    @Test
    @DisplayName("updateRoles — save() se llama exactamente una vez — los cambios quedan persistidos")
    void updateRoles_saveCalledExactlyOnce() {
        UpdateRolesRequest request = new UpdateRolesRequest(List.of("user"));
        User savedUser = buildUser(TARGET_ID, "auth0|target456", "target@example.com", "Target User", new String[]{"user"});

        when(userRepository.findById(TARGET_ID)).thenReturn(Optional.of(targetUser));
        when(userRepository.findByAuth0Id(ADMIN_AUTH0_ID)).thenReturn(Optional.of(adminUser));
        when(userRepository.save(targetUser)).thenReturn(savedUser);
        when(userMapper.toResponse(savedUser)).thenReturn(buildResponse(savedUser));

        userService.updateRoles(TARGET_ID, request, ADMIN_AUTH0_ID);

        // Criterio: los cambios de rol quedan registrados (updatedAt se actualiza vía @UpdateTimestamp al hacer save)
        verify(userRepository, times(1)).save(targetUser);
    }

    @Test
    @DisplayName("updateRoles — el array de roles persistido coincide exactamente con el request")
    void updateRoles_rolesArrayPersistedCorrectly() {
        // Criterio: PUT acepta la lista y la persiste correctamente
        UpdateRolesRequest request = new UpdateRolesRequest(List.of("admin", "user"));
        User savedUser = buildUser(TARGET_ID, "auth0|target456", "target@example.com", "Target User", new String[]{"admin", "user"});

        when(userRepository.findById(TARGET_ID)).thenReturn(Optional.of(targetUser));
        when(userRepository.findByAuth0Id(ADMIN_AUTH0_ID)).thenReturn(Optional.of(adminUser));
        when(userRepository.save(targetUser)).thenReturn(savedUser);
        when(userMapper.toResponse(savedUser)).thenReturn(buildResponse(savedUser));

        userService.updateRoles(TARGET_ID, request, ADMIN_AUTH0_ID);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getRoles()).containsExactlyInAnyOrder("admin", "user");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private User buildUser(Long id, String auth0Id, String email, String name, String[] roles) {
        return User.builder()
                .id(id)
                .auth0Id(auth0Id)
                .email(email)
                .name(name)
                .phone(null)
                .roles(roles)
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    private UserResponse buildResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .auth0Id(user.getAuth0Id())
                .email(user.getEmail())
                .name(user.getName())
                .phone(user.getPhone())
                .roles(user.getRoles())
                .active(user.getActive())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}

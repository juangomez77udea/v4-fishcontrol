package com.jcgj.fishControl.msvc_user.service;

import com.jcgj.fishControl.msvc_user.dto.request.SyncUserRequest;
import com.jcgj.fishControl.msvc_user.dto.response.UserResponse;
import com.jcgj.fishControl.msvc_user.entity.User;
import com.jcgj.fishControl.msvc_user.mapper.UserMapper;
import com.jcgj.fishControl.msvc_user.repository.UserRepository;
import com.jcgj.fishControl.msvc_user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("HU-01 — syncUser")
class UserServiceSyncTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserServiceImpl userService;

    private static final String AUTH0_ID = "auth0|abc123";
    private static final String EMAIL    = "juan@example.com";
    private static final String NAME     = "Juan García";

    private SyncUserRequest request;

    @BeforeEach
    void setUp() {
        request = new SyncUserRequest(AUTH0_ID, EMAIL, NAME);
    }

    @Test
    @DisplayName("Crea un usuario nuevo cuando no existe en BD")
    void syncUser_createNewUser() {
        // Arrange
        when(userRepository.findByAuth0Id(AUTH0_ID)).thenReturn(Optional.empty());

        User savedUser = buildUser(1L, AUTH0_ID, EMAIL, NAME);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        UserResponse expectedResponse = buildResponse(savedUser);
        when(userMapper.toResponse(savedUser)).thenReturn(expectedResponse);

        // Act
        UserResponse result = userService.syncUser(request);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getAuth0Id()).isEqualTo(AUTH0_ID);
        assertThat(result.getEmail()).isEqualTo(EMAIL);
        assertThat(result.getName()).isEqualTo(NAME);

        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    @DisplayName("Actualiza email y nombre si el usuario ya existe y los datos cambiaron")
    void syncUser_updateExistingUser_whenDataChanged() {
        // Arrange — usuario existente con datos distintos
        User existing = buildUser(1L, AUTH0_ID, "viejo@email.com", "Nombre Viejo");
        when(userRepository.findByAuth0Id(AUTH0_ID)).thenReturn(Optional.of(existing));

        User updatedUser = buildUser(1L, AUTH0_ID, EMAIL, NAME);
        when(userRepository.save(existing)).thenReturn(updatedUser);

        UserResponse expectedResponse = buildResponse(updatedUser);
        when(userMapper.toResponse(updatedUser)).thenReturn(expectedResponse);

        // Act
        UserResponse result = userService.syncUser(request);

        // Assert
        assertThat(result.getEmail()).isEqualTo(EMAIL);
        assertThat(result.getName()).isEqualTo(NAME);
        verify(userRepository, times(1)).save(existing);
    }

    @Test
    @DisplayName("No persiste si el usuario ya existe y los datos no cambiaron")
    void syncUser_noSave_whenDataUnchanged() {
        // Arrange — usuario existente con los mismos datos del request
        User existing = buildUser(1L, AUTH0_ID, EMAIL, NAME);
        when(userRepository.findByAuth0Id(AUTH0_ID)).thenReturn(Optional.of(existing));

        UserResponse expectedResponse = buildResponse(existing);
        when(userMapper.toResponse(existing)).thenReturn(expectedResponse);

        // Act
        userService.syncUser(request);

        // Assert — no debe guardarse si no hubo cambios
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("No crea duplicados para el mismo auth0Id")
    void syncUser_noDuplicate_sameAuth0Id() {
        // Arrange
        User existing = buildUser(1L, AUTH0_ID, EMAIL, NAME);
        when(userRepository.findByAuth0Id(AUTH0_ID)).thenReturn(Optional.of(existing));
        when(userMapper.toResponse(existing)).thenReturn(buildResponse(existing));

        // Primera llamada
        userService.syncUser(request);
        // Segunda llamada con el mismo auth0Id
        userService.syncUser(request);

        // findByAuth0Id debe haberse llamado dos veces pero save 0 veces (sin cambios)
        verify(userRepository, times(2)).findByAuth0Id(AUTH0_ID);
        verify(userRepository, never()).save(any());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private User buildUser(Long id, String auth0Id, String email, String name) {
        return User.builder()
                .id(id)
                .auth0Id(auth0Id)
                .email(email)
                .name(name)
                .roles(new String[]{})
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
                .roles(user.getRoles())
                .active(user.getActive())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
package com.jcgj.fishControl.msvc_user.service;

import com.jcgj.fishControl.msvc_user.dto.request.UpdateUserRequest;
import com.jcgj.fishControl.msvc_user.dto.response.UserResponse;
import com.jcgj.fishControl.msvc_user.entity.User;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("HU-03 — updateProfile")
class UserServiceUpdateTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserServiceImpl userService;

    private static final String AUTH0_ID       = "auth0|abc123";
    private static final String EMAIL          = "juan@example.com";
    private static final String ORIGINAL_NAME  = "Juan García";
    private static final String ORIGINAL_PHONE = "+521234567890";
    private static final String NEW_NAME       = "Juan Carlos García";
    private static final String NEW_PHONE      = "+521098765432";

    private User existingUser;

    @BeforeEach
    void setUp() {
        existingUser = buildUser(1L, AUTH0_ID, EMAIL, ORIGINAL_NAME, ORIGINAL_PHONE);
    }

    // ── Criterios de Aceptación ───────────────────────────────────────────────

    @Test
    @DisplayName("Actualiza nombre y teléfono correctamente — happy path completo")
    void updateProfile_updatesNameAndPhone_success() {
        // Arrange
        UpdateUserRequest request = new UpdateUserRequest(NEW_NAME, NEW_PHONE);
        User savedUser = buildUser(1L, AUTH0_ID, EMAIL, NEW_NAME, NEW_PHONE);
        UserResponse expectedResponse = buildResponse(savedUser);

        when(userRepository.findByAuth0Id(AUTH0_ID)).thenReturn(Optional.of(existingUser));
        when(userRepository.save(existingUser)).thenReturn(savedUser);
        when(userMapper.toResponse(savedUser)).thenReturn(expectedResponse);

        // Act
        UserResponse result = userService.updateProfile(AUTH0_ID, request);

        // Assert — criterio: 200 OK con UserDTO actualizado
        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo(NEW_NAME);
        assertThat(result.getPhone()).isEqualTo(NEW_PHONE);

        // Criterio: save se llama exactamente una vez (los cambios se persisten)
        verify(userRepository, times(1)).save(existingUser);
    }

    @Test
    @DisplayName("Cuando phone es null, el teléfono existente no se sobreescribe")
    void updateProfile_phoneIsNull_keepsPreviousPhone() {
        // Arrange — solo se envía el nombre, phone=null
        UpdateUserRequest request = new UpdateUserRequest(NEW_NAME, null);

        User savedUser = buildUser(1L, AUTH0_ID, EMAIL, NEW_NAME, ORIGINAL_PHONE);
        UserResponse expectedResponse = buildResponse(savedUser);

        when(userRepository.findByAuth0Id(AUTH0_ID)).thenReturn(Optional.of(existingUser));
        when(userRepository.save(existingUser)).thenReturn(savedUser);
        when(userMapper.toResponse(savedUser)).thenReturn(expectedResponse);

        // Act
        UserResponse result = userService.updateProfile(AUTH0_ID, request);

        // Assert — el teléfono original no fue sobreescrito
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getPhone()).isEqualTo(ORIGINAL_PHONE);
        assertThat(captor.getValue().getName()).isEqualTo(NEW_NAME);
    }

    @Test
    @DisplayName("Actualiza nombre correctamente aunque el teléfono no cambie")
    void updateProfile_updatesOnlyName_whenPhoneIsNull() {
        // Arrange
        UpdateUserRequest request = new UpdateUserRequest(NEW_NAME, null);
        User savedUser = buildUser(1L, AUTH0_ID, EMAIL, NEW_NAME, ORIGINAL_PHONE);

        when(userRepository.findByAuth0Id(AUTH0_ID)).thenReturn(Optional.of(existingUser));
        when(userRepository.save(existingUser)).thenReturn(savedUser);
        when(userMapper.toResponse(savedUser)).thenReturn(buildResponse(savedUser));

        // Act
        UserResponse result = userService.updateProfile(AUTH0_ID, request);

        // Assert — el nombre fue actualizado
        assertThat(result.getName()).isEqualTo(NEW_NAME);
        verify(userRepository, times(1)).save(existingUser);
    }

    // ── Criterios de Rechazo ──────────────────────────────────────────────────

    @Test
    @DisplayName("Lanza UserNotFoundException cuando el usuario no existe — retorna 404")
    void updateProfile_userNotFound_throwsUserNotFoundException() {
        // Arrange
        UpdateUserRequest request = new UpdateUserRequest(NEW_NAME, NEW_PHONE);
        when(userRepository.findByAuth0Id(AUTH0_ID)).thenReturn(Optional.empty());

        // Act & Assert — criterio de rechazo: usuario no encontrado lanza excepción
        assertThatThrownBy(() -> userService.updateProfile(AUTH0_ID, request))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining(AUTH0_ID);

        // Criterio: save NO se llama si el usuario no existe
        verify(userRepository, never()).save(any());
        verify(userMapper, never()).toResponse(any());
    }

    @Test
    @DisplayName("Los campos auth0Id y email NO son modificables desde updateProfile")
    void updateProfile_auth0IdAndEmail_areNotModified() {
        // Arrange
        UpdateUserRequest request = new UpdateUserRequest(NEW_NAME, NEW_PHONE);
        User savedUser = buildUser(1L, AUTH0_ID, EMAIL, NEW_NAME, NEW_PHONE);

        when(userRepository.findByAuth0Id(AUTH0_ID)).thenReturn(Optional.of(existingUser));
        when(userRepository.save(existingUser)).thenReturn(savedUser);
        when(userMapper.toResponse(savedUser)).thenReturn(buildResponse(savedUser));

        // Act
        userService.updateProfile(AUTH0_ID, request);

        // Assert — capturar el objeto que se guarda y verificar que auth0Id y email no cambiaron
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());

        assertThat(captor.getValue().getAuth0Id()).isEqualTo(AUTH0_ID);
        assertThat(captor.getValue().getEmail()).isEqualTo(EMAIL);
    }

    @Test
    @DisplayName("save() se llama exactamente una vez — los cambios se persisten")
    void updateProfile_save_isCalledExactlyOnce() {
        // Arrange
        UpdateUserRequest request = new UpdateUserRequest(NEW_NAME, NEW_PHONE);
        User savedUser = buildUser(1L, AUTH0_ID, EMAIL, NEW_NAME, NEW_PHONE);

        when(userRepository.findByAuth0Id(AUTH0_ID)).thenReturn(Optional.of(existingUser));
        when(userRepository.save(existingUser)).thenReturn(savedUser);
        when(userMapper.toResponse(savedUser)).thenReturn(buildResponse(savedUser));

        // Act
        userService.updateProfile(AUTH0_ID, request);

        // Assert — criterio de rechazo: el endpoint no puede responder 200 sin persistir
        verify(userRepository, times(1)).save(existingUser);
    }

    @Test
    @DisplayName("Solo se actualiza el perfil del usuario dueño del auth0Id recibido")
    void updateProfile_onlyUpdatesOwnerProfile() {
        // Arrange — se pasa el AUTH0_ID del token (no de otro usuario)
        UpdateUserRequest request = new UpdateUserRequest(NEW_NAME, NEW_PHONE);
        String otherAuth0Id = "auth0|other999";

        when(userRepository.findByAuth0Id(AUTH0_ID)).thenReturn(Optional.of(existingUser));
        when(userRepository.save(existingUser)).thenReturn(existingUser);
        when(userMapper.toResponse(existingUser)).thenReturn(buildResponse(existingUser));

        // Act
        userService.updateProfile(AUTH0_ID, request);

        // Assert — el repositorio NUNCA busca por el auth0Id de otro usuario
        verify(userRepository, never()).findByAuth0Id(otherAuth0Id);
        verify(userRepository, times(1)).findByAuth0Id(AUTH0_ID);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private User buildUser(Long id, String auth0Id, String email, String name, String phone) {
        return User.builder()
                .id(id)
                .auth0Id(auth0Id)
                .email(email)
                .name(name)
                .phone(phone)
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
                .phone(user.getPhone())
                .roles(user.getRoles())
                .active(user.getActive())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}

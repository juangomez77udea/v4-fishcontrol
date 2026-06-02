package com.jcgj.fishControl.msvc_user.service;

import com.jcgj.fishControl.msvc_user.dto.response.UserResponse;
import com.jcgj.fishControl.msvc_user.entity.User;
import com.jcgj.fishControl.msvc_user.exception.UserNotFoundException;
import com.jcgj.fishControl.msvc_user.mapper.UserMapper;
import com.jcgj.fishControl.msvc_user.repository.UserRepository;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("HU-02 — getAuthenticatedUser")
class UserServiceGetMeTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserServiceImpl userService;

    private static final String AUTH0_ID = "auth0|abc123";
    private static final String EMAIL    = "juan@example.com";
    private static final String NAME     = "Juan García";

    private User existingUser;
    private UserResponse expectedResponse;

    @BeforeEach
    void setUp() {
        existingUser = buildUser(1L, AUTH0_ID, EMAIL, NAME);
        expectedResponse = buildResponse(existingUser);
    }

    // ── Criterios de Aceptación ───────────────────────────────────────────────

    @Test
    @DisplayName("Retorna UserResponse con todos los campos cuando el usuario existe")
    void getAuthenticatedUser_userExists_returnsUserResponse() {
        // Arrange
        when(userRepository.findByAuth0Id(AUTH0_ID)).thenReturn(Optional.of(existingUser));
        when(userMapper.toResponse(existingUser)).thenReturn(expectedResponse);

        // Act
        UserResponse result = userService.getAuthenticatedUser(AUTH0_ID);

        // Assert — criterio: retorna UserDTO con id, auth0Id, email, name, roles y fechas
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getAuth0Id()).isEqualTo(AUTH0_ID);
        assertThat(result.getEmail()).isEqualTo(EMAIL);
        assertThat(result.getName()).isEqualTo(NAME);
        assertThat(result.getRoles()).isNotNull();
        assertThat(result.getCreatedAt()).isNotNull();
        assertThat(result.getUpdatedAt()).isNotNull();

        verify(userRepository, times(1)).findByAuth0Id(AUTH0_ID);
        verify(userMapper, times(1)).toResponse(existingUser);
    }

    // ── Criterios de Rechazo ──────────────────────────────────────────────────

    @Test
    @DisplayName("Lanza UserNotFoundException con mensaje descriptivo cuando el usuario no existe localmente")
    void getAuthenticatedUser_userNotFound_throwsUserNotFoundException() {
        // Arrange
        when(userRepository.findByAuth0Id(AUTH0_ID)).thenReturn(Optional.empty());

        // Act & Assert — criterio: retorna 404 con mensaje descriptivo
        assertThatThrownBy(() -> userService.getAuthenticatedUser(AUTH0_ID))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining(AUTH0_ID);

        verify(userRepository, times(1)).findByAuth0Id(AUTH0_ID);
        verify(userMapper, never()).toResponse(any());
    }

    @Test
    @DisplayName("Solo retorna datos del usuario con el auth0Id del token, no de otro usuario")
    void getAuthenticatedUser_onlyReturnsOwnerData() {
        // Arrange — usuario A
        String otherAuth0Id = "auth0|other999";
        User otherUser = buildUser(2L, otherAuth0Id, "otro@example.com", "Otro Usuario");
        when(userRepository.findByAuth0Id(AUTH0_ID)).thenReturn(Optional.of(existingUser));
        when(userMapper.toResponse(existingUser)).thenReturn(expectedResponse);

        // Act — se consulta con AUTH0_ID, NO con otherAuth0Id
        UserResponse result = userService.getAuthenticatedUser(AUTH0_ID);

        // Assert — el resultado corresponde solo al dueño del token
        assertThat(result.getAuth0Id()).isEqualTo(AUTH0_ID);
        assertThat(result.getAuth0Id()).isNotEqualTo(otherAuth0Id);

        verify(userRepository, never()).findByAuth0Id(otherAuth0Id);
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

package com.jcgj.fishControl.msvc_user.service;

import com.jcgj.fishControl.msvc_user.dto.response.PagedUsersResponse;
import com.jcgj.fishControl.msvc_user.dto.response.UserResponse;
import com.jcgj.fishControl.msvc_user.entity.User;
import com.jcgj.fishControl.msvc_user.mapper.UserMapper;
import com.jcgj.fishControl.msvc_user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("HU-05 — Listado paginado de usuarios (solo ADMIN)")
class UserServiceListTest {

    @Mock private UserRepository userRepository;
    @Mock private UserMapper userMapper;
    @InjectMocks private UserServiceImpl userService;

    private User userAdmin;
    private User userRegular;
    private UserResponse responseAdmin;
    private UserResponse responseRegular;

    @BeforeEach
    void setUp() {
        userAdmin = buildUser(1L, "auth0|admin1", "admin@fish.com", "Admin User", new String[]{"admin"});
        userRegular = buildUser(2L, "auth0|user2", "carlos@fish.com", "Carlos Lopez", new String[]{"user"});

        responseAdmin = buildResponse(1L, "admin@fish.com", "Admin User", new String[]{"admin"});
        responseRegular = buildResponse(2L, "carlos@fish.com", "Carlos Lopez", new String[]{"user"});
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CA: sin filtros — retorna todos los usuarios con metadata de paginación
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Sin filtros — retorna Page con todos los usuarios y metadata correcta")
    void sinFiltros_retornaPageConTodosLosUsuarios() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<User> pageResult = new PageImpl<>(List.of(userAdmin, userRegular), pageable, 2);

        when(userRepository.findByFilters(null, null, pageable)).thenReturn(pageResult);
        when(userMapper.toResponse(userAdmin)).thenReturn(responseAdmin);
        when(userMapper.toResponse(userRegular)).thenReturn(responseRegular);

        PagedUsersResponse result = userService.listUsers(null, null, pageable);

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getTotalPages()).isEqualTo(1);
        assertThat(result.getPage()).isEqualTo(0);
        assertThat(result.getSize()).isEqualTo(20);
        assertThat(result.isLast()).isTrue();

        verify(userRepository).findByFilters(null, null, pageable);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CA: filtro por email parcial
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Filtro por email — pasa el valor al repository con búsqueda parcial")
    void filtroEmail_retornaUsuariosConEmailParcial() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<User> pageResult = new PageImpl<>(List.of(userRegular), pageable, 1);

        when(userRepository.findByFilters("carlos", null, pageable)).thenReturn(pageResult);
        when(userMapper.toResponse(userRegular)).thenReturn(responseRegular);

        PagedUsersResponse result = userService.listUsers("carlos", null, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getEmail()).isEqualTo("carlos@fish.com");
        assertThat(result.getTotalElements()).isEqualTo(1);

        verify(userRepository).findByFilters("carlos", null, pageable);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CA: filtro por rol
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Filtro por rol — pasa el valor al repository y filtra correctamente")
    void filtroRole_retornaUsuariosConRol() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<User> pageResult = new PageImpl<>(List.of(userAdmin), pageable, 1);

        when(userRepository.findByFilters(null, "admin", pageable)).thenReturn(pageResult);
        when(userMapper.toResponse(userAdmin)).thenReturn(responseAdmin);

        PagedUsersResponse result = userService.listUsers(null, "admin", pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getRoles()).contains("admin");
        assertThat(result.getTotalElements()).isEqualTo(1);

        verify(userRepository).findByFilters(null, "admin", pageable);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CA: ambos filtros combinados
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Ambos filtros — email y role se pasan juntos al repository")
    void ambosFiltros_seCombinan() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<User> pageResult = new PageImpl<>(List.of(userAdmin), pageable, 1);

        when(userRepository.findByFilters("admin", "admin", pageable)).thenReturn(pageResult);
        when(userMapper.toResponse(userAdmin)).thenReturn(responseAdmin);

        PagedUsersResponse result = userService.listUsers("admin", "admin", pageable);

        assertThat(result.getContent()).hasSize(1);

        verify(userRepository).findByFilters("admin", "admin", pageable);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CA: resultado vacío — retorna Page vacía con metadata
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Sin resultados — retorna Page vacía con totalElements=0 y content=[]")
    void resultadoVacio_retornaPageVaciaConMetadata() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<User> pageVacia = new PageImpl<>(List.of(), pageable, 0);

        when(userRepository.findByFilters(null, null, pageable)).thenReturn(pageVacia);

        PagedUsersResponse result = userService.listUsers(null, null, pageable);

        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isEqualTo(0);
        assertThat(result.getTotalPages()).isEqualTo(0);
        assertThat(result.isLast()).isTrue();

        verify(userMapper, never()).toResponse(any());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CR: string en blanco tratado como sin filtro (no pasa string vacío al repo)
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Email en blanco — se normaliza a null antes de pasarlo al repository")
    void emailEnBlanco_normalizaANull() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<User> pageResult = new PageImpl<>(List.of(userAdmin, userRegular), pageable, 2);

        when(userRepository.findByFilters(null, null, pageable)).thenReturn(pageResult);
        when(userMapper.toResponse(any())).thenReturn(responseAdmin);

        userService.listUsers("   ", null, pageable);

        // Debe pasar null, no el string en blanco
        verify(userRepository).findByFilters(null, null, pageable);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CA: paginación con page > 0 y múltiples páginas
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Segunda página — metadata refleja el número de página y last=false correctamente")
    void segundaPagina_metadataCorrecta() {
        Pageable pageable = PageRequest.of(1, 2);
        Page<User> pageResult = new PageImpl<>(List.of(userRegular), pageable, 5);

        when(userRepository.findByFilters(null, null, pageable)).thenReturn(pageResult);
        when(userMapper.toResponse(userRegular)).thenReturn(responseRegular);

        PagedUsersResponse result = userService.listUsers(null, null, pageable);

        assertThat(result.getPage()).isEqualTo(1);
        assertThat(result.getSize()).isEqualTo(2);
        assertThat(result.getTotalElements()).isEqualTo(5);
        assertThat(result.getTotalPages()).isEqualTo(3);
        assertThat(result.isLast()).isFalse();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private User buildUser(Long id, String auth0Id, String email, String name, String[] roles) {
        return User.builder()
                .id(id)
                .auth0Id(auth0Id)
                .email(email)
                .name(name)
                .roles(roles)
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    private UserResponse buildResponse(Long id, String email, String name, String[] roles) {
        return UserResponse.builder()
                .id(id)
                .email(email)
                .name(name)
                .roles(roles)
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }
}

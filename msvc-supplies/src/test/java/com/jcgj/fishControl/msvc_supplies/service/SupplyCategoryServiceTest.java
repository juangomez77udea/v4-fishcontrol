package com.jcgj.fishControl.msvc_supplies.service;

import com.jcgj.fishControl.msvc_supplies.dto.request.SupplyCategoryRequestDto;
import com.jcgj.fishControl.msvc_supplies.dto.response.SupplyCategoryResponseDto;
import com.jcgj.fishControl.msvc_supplies.entity.SupplyCategory;
import com.jcgj.fishControl.msvc_supplies.exception.CategoryHasSuppliesException;
import com.jcgj.fishControl.msvc_supplies.exception.DuplicateCategoryNameException;
import com.jcgj.fishControl.msvc_supplies.exception.SupplyCategoryNotFoundException;
import com.jcgj.fishControl.msvc_supplies.mapper.SupplyCategoryMapper;
import com.jcgj.fishControl.msvc_supplies.repository.SupplyCategoryRepository;
import com.jcgj.fishControl.msvc_supplies.repository.SupplyRepository;
import com.jcgj.fishControl.msvc_supplies.service.impl.SupplyCategoryServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SupplyCategoryService — pruebas unitarias")
class SupplyCategoryServiceTest {

    @Mock
    private SupplyCategoryRepository supplyCategoryRepository;

    @Mock
    private SupplyRepository supplyRepository;

    @Mock
    private SupplyCategoryMapper supplyCategoryMapper;

    @InjectMocks
    private SupplyCategoryServiceImpl supplyCategoryService;

    // ------------------------------------------------------------------ create
    @Test
    @DisplayName("create — éxito: devuelve DTO correctamente")
    void create_success() {
        SupplyCategoryRequestDto dto = new SupplyCategoryRequestDto("Alimentos", "Alimentos para peces");
        SupplyCategory entity = SupplyCategory.builder()
                .id(1L).name("Alimentos").description("Alimentos para peces")
                .createdAt(LocalDateTime.now()).updatedAt(LocalDateTime.now()).build();
        SupplyCategoryResponseDto responseDto = SupplyCategoryResponseDto.builder()
                .id(1L).name("Alimentos").build();

        when(supplyCategoryRepository.existsByName("Alimentos")).thenReturn(false);
        when(supplyCategoryRepository.save(any(SupplyCategory.class))).thenReturn(entity);
        when(supplyCategoryMapper.toResponse(entity)).thenReturn(responseDto);

        SupplyCategoryResponseDto result = supplyCategoryService.create(dto);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("Alimentos");
        verify(supplyCategoryRepository).save(any(SupplyCategory.class));
    }

    @Test
    @DisplayName("create — falla: nombre duplicado lanza DuplicateCategoryNameException")
    void create_duplicateName_throws() {
        SupplyCategoryRequestDto dto = new SupplyCategoryRequestDto("Alimentos", null);

        when(supplyCategoryRepository.existsByName("Alimentos")).thenReturn(true);

        assertThatThrownBy(() -> supplyCategoryService.create(dto))
                .isInstanceOf(DuplicateCategoryNameException.class)
                .hasMessageContaining("Alimentos");

        verify(supplyCategoryRepository, never()).save(any());
    }

    // ------------------------------------------------------------------ findAll
    @Test
    @DisplayName("findAll — devuelve lista de categorías mapeadas")
    void findAll_returnsAll() {
        SupplyCategory cat = SupplyCategory.builder().id(1L).name("A").build();
        SupplyCategoryResponseDto dto = SupplyCategoryResponseDto.builder().id(1L).name("A").build();

        when(supplyCategoryRepository.findAll()).thenReturn(List.of(cat));
        when(supplyCategoryMapper.toResponse(cat)).thenReturn(dto);

        List<SupplyCategoryResponseDto> result = supplyCategoryService.findAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("A");
    }

    // ------------------------------------------------------------------ update
    @Test
    @DisplayName("update — éxito: actualiza nombre y descripción")
    void update_success() {
        SupplyCategory existing = SupplyCategory.builder()
                .id(1L).name("Antigua").description("desc").build();
        SupplyCategoryRequestDto dto = new SupplyCategoryRequestDto("Nueva", "nueva desc");
        SupplyCategoryResponseDto responseDto = SupplyCategoryResponseDto.builder()
                .id(1L).name("Nueva").build();

        when(supplyCategoryRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(supplyCategoryRepository.existsByNameAndIdNot("Nueva", 1L)).thenReturn(false);
        when(supplyCategoryRepository.save(existing)).thenReturn(existing);
        when(supplyCategoryMapper.toResponse(existing)).thenReturn(responseDto);

        SupplyCategoryResponseDto result = supplyCategoryService.update(1L, dto);

        assertThat(result.getName()).isEqualTo("Nueva");
    }

    @Test
    @DisplayName("update — falla: id no encontrado lanza SupplyCategoryNotFoundException")
    void update_notFound_throws() {
        when(supplyCategoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> supplyCategoryService.update(99L,
                new SupplyCategoryRequestDto("X", null)))
                .isInstanceOf(SupplyCategoryNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("update — falla: nombre duplicado en otro registro lanza DuplicateCategoryNameException")
    void update_duplicateName_throws() {
        SupplyCategory existing = SupplyCategory.builder().id(1L).name("Actual").build();

        when(supplyCategoryRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(supplyCategoryRepository.existsByNameAndIdNot("OtraNombre", 1L)).thenReturn(true);

        assertThatThrownBy(() -> supplyCategoryService.update(1L,
                new SupplyCategoryRequestDto("OtraNombre", null)))
                .isInstanceOf(DuplicateCategoryNameException.class);
    }

    // ------------------------------------------------------------------ delete
    @Test
    @DisplayName("delete — éxito: elimina categoría sin insumos")
    void delete_success() {
        when(supplyCategoryRepository.existsById(1L)).thenReturn(true);
        when(supplyRepository.existsByCategoryId(1L)).thenReturn(false);

        supplyCategoryService.delete(1L);

        verify(supplyCategoryRepository).deleteById(1L);
    }

    @Test
    @DisplayName("delete — falla: id no encontrado lanza SupplyCategoryNotFoundException")
    void delete_notFound_throws() {
        when(supplyCategoryRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> supplyCategoryService.delete(99L))
                .isInstanceOf(SupplyCategoryNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("delete — falla: categoría con insumos lanza CategoryHasSuppliesException")
    void delete_hasSupplies_throws() {
        when(supplyCategoryRepository.existsById(1L)).thenReturn(true);
        when(supplyRepository.existsByCategoryId(1L)).thenReturn(true);

        assertThatThrownBy(() -> supplyCategoryService.delete(1L))
                .isInstanceOf(CategoryHasSuppliesException.class)
                .hasMessageContaining("1");

        verify(supplyCategoryRepository, never()).deleteById(any());
    }
}

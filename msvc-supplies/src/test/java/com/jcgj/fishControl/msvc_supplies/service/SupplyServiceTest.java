package com.jcgj.fishControl.msvc_supplies.service;

import com.jcgj.fishControl.msvc_supplies.dto.request.StockOperationDto;
import com.jcgj.fishControl.msvc_supplies.dto.request.SupplyRequestDto;
import com.jcgj.fishControl.msvc_supplies.dto.response.SupplyCategoryResponseDto;
import com.jcgj.fishControl.msvc_supplies.dto.response.SupplyResponseDto;
import com.jcgj.fishControl.msvc_supplies.entity.Supply;
import com.jcgj.fishControl.msvc_supplies.entity.SupplyCategory;
import com.jcgj.fishControl.msvc_supplies.enums.StockOperation;
import com.jcgj.fishControl.msvc_supplies.enums.UnitType;
import com.jcgj.fishControl.msvc_supplies.exception.InsufficientStockException;
import com.jcgj.fishControl.msvc_supplies.exception.SupplyCategoryNotFoundException;
import com.jcgj.fishControl.msvc_supplies.exception.SupplyNotFoundException;
import com.jcgj.fishControl.msvc_supplies.mapper.SupplyMapper;
import com.jcgj.fishControl.msvc_supplies.repository.SupplyCategoryRepository;
import com.jcgj.fishControl.msvc_supplies.repository.SupplyRepository;
import com.jcgj.fishControl.msvc_supplies.service.impl.SupplyServiceImpl;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SupplyService — pruebas unitarias")
class SupplyServiceTest {

    @Mock
    private SupplyRepository supplyRepository;

    @Mock
    private SupplyCategoryRepository supplyCategoryRepository;

    @Mock
    private SupplyMapper supplyMapper;

    @InjectMocks
    private SupplyServiceImpl supplyService;

    // ------------------------------------------------------------------ helpers
    private SupplyCategory buildCategory() {
        return SupplyCategory.builder().id(1L).name("Alimentos").build();
    }

    private Supply buildSupply(BigDecimal stock) {
        return Supply.builder()
                .id(1L)
                .name("Pellet")
                .category(buildCategory())
                .unit(UnitType.KG)
                .stock(stock)
                .minStock(new BigDecimal("2.000"))
                .build();
    }

    private SupplyResponseDto buildSupplyDto(BigDecimal stock) {
        return SupplyResponseDto.builder()
                .id(1L)
                .name("Pellet")
                .category(SupplyCategoryResponseDto.builder().id(1L).name("Alimentos").build())
                .unit(UnitType.KG)
                .stock(stock)
                .minStock(new BigDecimal("2.000"))
                .build();
    }

    // ------------------------------------------------------------------ create
    @Test
    @DisplayName("create — éxito: guarda insumo y devuelve DTO")
    void create_success() {
        SupplyRequestDto dto = new SupplyRequestDto(
                "Pellet", 1L, UnitType.KG,
                new BigDecimal("10.000"), new BigDecimal("2.000"),
                null, null, null);

        Supply supply = buildSupply(new BigDecimal("10.000"));
        SupplyResponseDto responseDto = buildSupplyDto(new BigDecimal("10.000"));

        when(supplyCategoryRepository.findById(1L)).thenReturn(Optional.of(buildCategory()));
        when(supplyRepository.save(any(Supply.class))).thenReturn(supply);
        when(supplyMapper.toResponse(supply)).thenReturn(responseDto);

        SupplyResponseDto result = supplyService.create(dto);

        assertThat(result.getName()).isEqualTo("Pellet");
        assertThat(result.getStock()).isEqualByComparingTo("10.000");
        verify(supplyRepository).save(any(Supply.class));
    }

    @Test
    @DisplayName("create — falla: categoryId inválido lanza SupplyCategoryNotFoundException")
    void create_invalidCategory_throws() {
        SupplyRequestDto dto = new SupplyRequestDto(
                "Pellet", 99L, UnitType.KG,
                new BigDecimal("10.000"), new BigDecimal("2.000"),
                null, null, null);

        when(supplyCategoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> supplyService.create(dto))
                .isInstanceOf(SupplyCategoryNotFoundException.class)
                .hasMessageContaining("99");

        verify(supplyRepository, never()).save(any());
    }

    // ------------------------------------------------------------------ findById
    @Test
    @DisplayName("findById — éxito: devuelve DTO correctamente")
    void findById_success() {
        Supply supply = buildSupply(new BigDecimal("10.000"));
        SupplyResponseDto dto = buildSupplyDto(new BigDecimal("10.000"));

        when(supplyRepository.findById(1L)).thenReturn(Optional.of(supply));
        when(supplyMapper.toResponse(supply)).thenReturn(dto);

        SupplyResponseDto result = supplyService.findById(1L);

        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("findById — falla: id no encontrado lanza SupplyNotFoundException")
    void findById_notFound_throws() {
        when(supplyRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> supplyService.findById(99L))
                .isInstanceOf(SupplyNotFoundException.class)
                .hasMessageContaining("99");
    }

    // ------------------------------------------------------------------ delete
    @Test
    @DisplayName("delete — éxito")
    void delete_success() {
        when(supplyRepository.existsById(1L)).thenReturn(true);

        supplyService.delete(1L);

        verify(supplyRepository).deleteById(1L);
    }

    @Test
    @DisplayName("delete — falla: id no encontrado lanza SupplyNotFoundException")
    void delete_notFound_throws() {
        when(supplyRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> supplyService.delete(99L))
                .isInstanceOf(SupplyNotFoundException.class);
    }

    // ------------------------------------------------------------------ updateStock ADD
    @Test
    @DisplayName("updateStock ADD — éxito: suma cantidad al stock")
    void updateStock_add_success() {
        BigDecimal initial = new BigDecimal("10.000");
        BigDecimal added = new BigDecimal("5.000");
        BigDecimal expected = new BigDecimal("15.000");

        Supply supply = buildSupply(initial);
        SupplyResponseDto dto = buildSupplyDto(expected);
        StockOperationDto opDto = new StockOperationDto(added, StockOperation.ADD);

        when(supplyRepository.findById(1L)).thenReturn(Optional.of(supply));
        when(supplyRepository.save(supply)).thenReturn(supply);
        when(supplyMapper.toResponse(supply)).thenReturn(dto);

        SupplyResponseDto result = supplyService.updateStock(1L, opDto);

        assertThat(result.getStock()).isEqualByComparingTo(expected);
        assertThat(supply.getStock()).isEqualByComparingTo(expected);
    }

    // ------------------------------------------------------------------ updateStock SUBTRACT
    @Test
    @DisplayName("updateStock SUBTRACT — éxito: resta cantidad al stock")
    void updateStock_subtract_success() {
        BigDecimal initial = new BigDecimal("10.000");
        BigDecimal subtracted = new BigDecimal("3.000");
        BigDecimal expected = new BigDecimal("7.000");

        Supply supply = buildSupply(initial);
        SupplyResponseDto dto = buildSupplyDto(expected);
        StockOperationDto opDto = new StockOperationDto(subtracted, StockOperation.SUBTRACT);

        when(supplyRepository.findById(1L)).thenReturn(Optional.of(supply));
        when(supplyRepository.save(supply)).thenReturn(supply);
        when(supplyMapper.toResponse(supply)).thenReturn(dto);

        SupplyResponseDto result = supplyService.updateStock(1L, opDto);

        assertThat(result.getStock()).isEqualByComparingTo(expected);
    }

    @Test
    @DisplayName("updateStock SUBTRACT — falla: stock insuficiente lanza InsufficientStockException")
    void updateStock_subtract_insufficient_throws() {
        Supply supply = buildSupply(new BigDecimal("1.000"));
        StockOperationDto opDto = new StockOperationDto(new BigDecimal("5.000"), StockOperation.SUBTRACT);

        when(supplyRepository.findById(1L)).thenReturn(Optional.of(supply));

        assertThatThrownBy(() -> supplyService.updateStock(1L, opDto))
                .isInstanceOf(InsufficientStockException.class);

        verify(supplyRepository, never()).save(any());
    }

    // ------------------------------------------------------------------ findLowStock
    @Test
    @DisplayName("findLowStock — devuelve página de insumos con bajo stock")
    void findLowStock_returnsPage() {
        Pageable pageable = PageRequest.of(0, 10);
        Supply supply = buildSupply(new BigDecimal("1.000")); // stock < minStock
        SupplyResponseDto dto = buildSupplyDto(new BigDecimal("1.000"));

        when(supplyRepository.findLowStock(pageable)).thenReturn(new PageImpl<>(List.of(supply)));
        when(supplyMapper.toResponse(supply)).thenReturn(dto);

        Page<SupplyResponseDto> result = supplyService.findLowStock(pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
    }
}

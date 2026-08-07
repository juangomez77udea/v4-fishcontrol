package com.jcgj.fishControl.msvc_pond_register.service.impl;

import com.jcgj.fishControl.msvc_pond_register.client.PondsClient;
import com.jcgj.fishControl.msvc_pond_register.client.dto.PondResponseDto;
import com.jcgj.fishControl.msvc_pond_register.dto.PondRegisterRequestDto;
import com.jcgj.fishControl.msvc_pond_register.dto.PondRegisterResponseDto;
import com.jcgj.fishControl.msvc_pond_register.dto.WeightUpdateDto;
import com.jcgj.fishControl.msvc_pond_register.entity.PondRegister;
import com.jcgj.fishControl.msvc_pond_register.entity.ProductionStage;
import com.jcgj.fishControl.msvc_pond_register.exception.*;
import com.jcgj.fishControl.msvc_pond_register.mapper.PondRegisterMapper;
import com.jcgj.fishControl.msvc_pond_register.repository.PondRegisterRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PondRegisterServiceImplTest {

    @Mock
    private PondRegisterRepository repository;

    @Mock
    private PondRegisterMapper mapper;

    @Mock
    private PondsClient pondsClient;

    @InjectMocks
    private PondRegisterServiceImpl service;

    private final PondResponseDto occupiedPond = PondResponseDto.builder()
            .id(1L)
            .pondType("ALEVINAJE")
            .status("OCCUPIED")
            .animalCount(400)
            .build();

    @Test
    void createDailyRegister_success() {
        PondRegisterRequestDto dto = PondRegisterRequestDto.builder()
                .pondId(1L)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .build();

        PondRegister entity = PondRegister.builder()
                .pondId(1L)
                .stage(ProductionStage.ALEVINAJE)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .build();

        PondRegister savedEntity = PondRegister.builder()
                .id(1L)
                .pondId(1L)
                .stage(ProductionStage.ALEVINAJE)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .build();

        PondRegisterResponseDto responseDto = PondRegisterResponseDto.builder()
                .id(1L)
                .pondId(1L)
                .stage(ProductionStage.ALEVINAJE)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .build();

        when(pondsClient.getPond(1L)).thenReturn(occupiedPond);
        when(mapper.toEntity(dto, ProductionStage.ALEVINAJE)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(savedEntity);
        when(mapper.toResponseDto(savedEntity)).thenReturn(responseDto);

        PondRegisterResponseDto result = service.createDailyRegister(dto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getStage()).isEqualTo(ProductionStage.ALEVINAJE);
        verify(repository).save(entity);
        verify(pondsClient).reportMortality(1L, 3);
    }

    @Test
    void createDailyRegister_pondAvailable() {
        PondRegisterRequestDto dto = PondRegisterRequestDto.builder()
                .pondId(1L)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .build();

        PondResponseDto availablePond = PondResponseDto.builder()
                .id(1L)
                .pondType("ALEVINAJE")
                .status("AVAILABLE")
                .build();

        when(pondsClient.getPond(1L)).thenReturn(availablePond);

        assertThatThrownBy(() -> service.createDailyRegister(dto))
                .isInstanceOf(PondEmptyException.class)
                .hasMessage("El estanque no tiene un lote activo asignado");
        verify(repository, never()).save(any());
    }

    @Test
    void createDailyRegister_pondNotFound() {
        PondRegisterRequestDto dto = PondRegisterRequestDto.builder()
                .pondId(999L)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .build();

        when(pondsClient.getPond(999L))
                .thenThrow(new PondNotFoundException("El estanque con ID 999 no existe"));

        assertThatThrownBy(() -> service.createDailyRegister(dto))
                .isInstanceOf(PondNotFoundException.class)
                .hasMessage("El estanque con ID 999 no existe");
        verify(repository, never()).save(any());
    }

    @Test
    void createDailyRegister_pondsDown() {
        PondRegisterRequestDto dto = PondRegisterRequestDto.builder()
                .pondId(1L)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .build();

        when(pondsClient.getPond(1L))
                .thenThrow(new PondsServiceUnavailableException(
                        "No se pudo comunicar con el servicio de estanques"));

        assertThatThrownBy(() -> service.createDailyRegister(dto))
                .isInstanceOf(PondsServiceUnavailableException.class)
                .hasMessage("No se pudo comunicar con el servicio de estanques");
        verify(repository, never()).save(any());
    }

    @Test
    void createDailyRegister_mortalityPropagationFails_registerStillSaved() {
        PondRegisterRequestDto dto = PondRegisterRequestDto.builder()
                .pondId(1L)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .build();

        PondRegister entity = PondRegister.builder()
                .pondId(1L)
                .stage(ProductionStage.ALEVINAJE)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .build();

        PondRegister savedEntity = PondRegister.builder()
                .id(1L)
                .pondId(1L)
                .stage(ProductionStage.ALEVINAJE)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .build();

        PondRegisterResponseDto responseDto = PondRegisterResponseDto.builder()
                .id(1L)
                .pondId(1L)
                .stage(ProductionStage.ALEVINAJE)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .build();

        when(pondsClient.getPond(1L)).thenReturn(occupiedPond);
        when(mapper.toEntity(dto, ProductionStage.ALEVINAJE)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(savedEntity);
        when(mapper.toResponseDto(savedEntity)).thenReturn(responseDto);
        doThrow(new PondsServiceUnavailableException("msvc-ponds no disponible"))
                .when(pondsClient).reportMortality(1L, 3);

        PondRegisterResponseDto result = service.createDailyRegister(dto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        verify(repository).save(entity);
        verify(pondsClient).reportMortality(1L, 3);
    }

    @Test
    void createDailyRegister_mortalityTooHigh_throwsException() {
        PondRegisterRequestDto dto = PondRegisterRequestDto.builder()
                .pondId(1L)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(999)
                .foodSuppliedGrams(1500.0)
                .build();

        PondRegister entity = PondRegister.builder()
                .pondId(1L)
                .stage(ProductionStage.ALEVINAJE)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(999)
                .foodSuppliedGrams(1500.0)
                .build();

        when(pondsClient.getPond(1L)).thenReturn(occupiedPond);
        when(mapper.toEntity(dto, ProductionStage.ALEVINAJE)).thenReturn(entity);
        doThrow(new InvalidMortalityException(
                "La mortalidad registrada supera los animales vivos en el estanque"))
                .when(pondsClient).reportMortality(1L, 999);

        assertThatThrownBy(() -> service.createDailyRegister(dto))
                .isInstanceOf(InvalidMortalityException.class)
                .hasMessage("La mortalidad registrada supera los animales vivos en el estanque");
        verify(repository).save(entity);
    }

    @Test
    void updateWeight_success() {
        Long registerId = 1L;
        WeightUpdateDto dto = WeightUpdateDto.builder()
                .averageWeightGrams(85.5)
                .build();

        PondRegister register = PondRegister.builder()
                .id(1L)
                .pondId(1L)
                .stage(ProductionStage.ALEVINAJE)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .build();

        PondRegister updatedRegister = PondRegister.builder()
                .id(1L)
                .pondId(1L)
                .stage(ProductionStage.ALEVINAJE)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .averageWeightGrams(85.5)
                .calculatedBiomassKg(34.2)
                .build();

        PondRegisterResponseDto responseDto = PondRegisterResponseDto.builder()
                .id(1L)
                .pondId(1L)
                .stage(ProductionStage.ALEVINAJE)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .averageWeightGrams(85.5)
                .calculatedBiomassKg(34.2)
                .build();

        when(repository.findById(registerId)).thenReturn(Optional.of(register));
        when(pondsClient.getPond(1L)).thenReturn(occupiedPond);
        when(repository.save(any(PondRegister.class))).thenReturn(updatedRegister);
        when(mapper.toResponseDto(updatedRegister)).thenReturn(responseDto);

        PondRegisterResponseDto result = service.updateWeight(registerId, dto);

        assertThat(result).isNotNull();
        assertThat(result.getAverageWeightGrams()).isEqualTo(85.5);
        assertThat(result.getCalculatedBiomassKg()).isEqualTo(34.2);
    }

    @Test
    void updateWeight_zeroAnimals() {
        Long registerId = 1L;
        WeightUpdateDto dto = WeightUpdateDto.builder()
                .averageWeightGrams(85.5)
                .build();

        PondRegister register = PondRegister.builder()
                .id(1L)
                .pondId(1L)
                .stage(ProductionStage.ALEVINAJE)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .build();

        PondResponseDto emptyPond = PondResponseDto.builder()
                .id(1L)
                .pondType("ALEVINAJE")
                .status("OCCUPIED")
                .animalCount(0)
                .build();

        when(repository.findById(registerId)).thenReturn(Optional.of(register));
        when(pondsClient.getPond(1L)).thenReturn(emptyPond);

        assertThatThrownBy(() -> service.updateWeight(registerId, dto))
                .isInstanceOf(NoBiomassCalculationException.class)
                .hasMessage("No se puede calcular la biomasa: el estanque no tiene animales activos");
        verify(repository, never()).save(any());
    }

    @Test
    void updateWeight_negativeWeight() {
        WeightUpdateDto dto = WeightUpdateDto.builder()
                .averageWeightGrams(-1.0)
                .build();

        jakarta.validation.Validation.buildDefaultValidatorFactory()
                .getValidator()
                .validate(dto);
    }

    @Test
    void updateWeight_registerNotFound() {
        Long registerId = 999L;
        WeightUpdateDto dto = WeightUpdateDto.builder()
                .averageWeightGrams(85.5)
                .build();

        when(repository.findById(registerId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateWeight(registerId, dto))
                .isInstanceOf(PondRegisterNotFoundException.class)
                .hasMessage("Registro no encontrado con ID: 999");
    }

    @Test
    void getRegistersByPond_withRange() {
        Long pondId = 1L;
        LocalDate from = LocalDate.of(2024, 1, 1);
        LocalDate to = LocalDate.of(2024, 12, 31);

        PondRegister register = PondRegister.builder()
                .id(1L)
                .pondId(1L)
                .stage(ProductionStage.ALEVINAJE)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .build();

        PondRegisterResponseDto responseDto = PondRegisterResponseDto.builder()
                .id(1L)
                .pondId(1L)
                .stage(ProductionStage.ALEVINAJE)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .build();

        when(repository.findByPondIdAndDateBetweenOrderByDateAsc(pondId, from, to))
                .thenReturn(List.of(register));
        when(mapper.toResponseDto(register)).thenReturn(responseDto);

        List<PondRegisterResponseDto> result = service.getRegistersByPond(pondId, from, to);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(1L);
    }

    @Test
    void getRegistersByPond_invalidRange() {
        Long pondId = 1L;
        LocalDate from = LocalDate.of(2024, 6, 1);
        LocalDate to = LocalDate.of(2024, 5, 1);

        assertThatThrownBy(() -> service.getRegistersByPond(pondId, from, to))
                .isInstanceOf(InvalidDateRangeException.class)
                .hasMessage("La fecha de inicio no puede ser posterior a la fecha de fin");
    }

    @Test
    void deleteRegister_success() {
        Long registerId = 1L;

        PondRegister register = PondRegister.builder()
                .id(1L)
                .pondId(1L)
                .stage(ProductionStage.ALEVINAJE)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .build();

        when(repository.findById(registerId)).thenReturn(Optional.of(register));

        service.deleteRegister(registerId);

        verify(repository).delete(register);
    }

    @Test
    void deleteRegister_notFound() {
        Long registerId = 999L;

        when(repository.findById(registerId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteRegister(registerId))
                .isInstanceOf(PondRegisterNotFoundException.class)
                .hasMessage("Registro no encontrado con ID: 999");
        verify(repository, never()).delete(any());
    }
}

package com.jcgj.fishControl.msvc_batches.service;

import com.jcgj.fishControl.msvc_batches.dto.BatchResponseDto;
import com.jcgj.fishControl.msvc_batches.entity.Batch;
import com.jcgj.fishControl.msvc_batches.entity.BatchStatus;
import com.jcgj.fishControl.msvc_batches.entity.FishSpecies;
import com.jcgj.fishControl.msvc_batches.exception.BatchNotFoundException;
import com.jcgj.fishControl.msvc_batches.mapper.BatchMapper;
import com.jcgj.fishControl.msvc_batches.repository.BatchRepository;
import com.jcgj.fishControl.msvc_batches.service.impl.BatchServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("HU-03 — getBatchById")
class BatchServiceGetByIdTest {

    @Mock
    private BatchRepository batchRepository;

    @Mock
    private BatchMapper batchMapper;

    @InjectMocks
    private BatchServiceImpl batchService;

    @Test
    @DisplayName("CA-03-1: Devuelve el lote cuando el ID existe")
    void getById_returnsBatch() {
        Batch batch = buildBatch(1L, BatchStatus.ACTIVE, 500, null);
        BatchResponseDto dto = buildDto(1L, BatchStatus.ACTIVE, 500, null);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(batch));
        when(batchMapper.toResponseDto(batch)).thenReturn(dto);

        BatchResponseDto result = batchService.getBatchById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getFishSpecies()).isEqualTo(FishSpecies.TILAPIA);
    }

    @Test
    @DisplayName("CA-03-2: La respuesta incluye currentAnimalCount actualizado")
    void getById_returnsCurrentAnimalCount() {
        Batch batch = buildBatch(1L, BatchStatus.ACTIVE, 450, null);
        BatchResponseDto dto = buildDto(1L, BatchStatus.ACTIVE, 450, null);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(batch));
        when(batchMapper.toResponseDto(batch)).thenReturn(dto);

        BatchResponseDto result = batchService.getBatchById(1L);

        assertThat(result.getCurrentAnimalCount()).isEqualTo(450);
    }

    @Test
    @DisplayName("CA-03-3: Si el lote fue faenado, slaughterDate contiene la fecha")
    void getById_slaughteredBatchHasSlaughterDate() {
        LocalDate slaughterDate = LocalDate.of(2024, 6, 1);
        Batch batch = buildBatch(1L, BatchStatus.SLAUGHTERED, 500, slaughterDate);
        BatchResponseDto dto = buildDto(1L, BatchStatus.SLAUGHTERED, 500, slaughterDate);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(batch));
        when(batchMapper.toResponseDto(batch)).thenReturn(dto);

        BatchResponseDto result = batchService.getBatchById(1L);

        assertThat(result.getStatus()).isEqualTo(BatchStatus.SLAUGHTERED);
        assertThat(result.getSlaughterDate()).isEqualTo(slaughterDate);
    }

    @Test
    @DisplayName("CR-03-1: Lanza BatchNotFoundException cuando el ID no existe")
    void getById_throwsNotFound() {
        when(batchRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> batchService.getBatchById(99L))
                .isInstanceOf(BatchNotFoundException.class)
                .hasMessageContaining("99");

        verify(batchMapper, never()).toResponseDto(any());
    }

    private Batch buildBatch(Long id, BatchStatus status, int currentCount, LocalDate slaughterDate) {
        return Batch.builder()
                .id(id)
                .fishSpecies(FishSpecies.TILAPIA)
                .entryDate(LocalDate.of(2024, 3, 15))
                .entryAgeDays(30)
                .initialAnimalCount(500)
                .currentAnimalCount(currentCount)
                .slaughterDate(slaughterDate)
                .status(status)
                .build();
    }

    private BatchResponseDto buildDto(Long id, BatchStatus status, int currentCount, LocalDate slaughterDate) {
        return BatchResponseDto.builder()
                .id(id)
                .fishSpecies(FishSpecies.TILAPIA)
                .entryDate(LocalDate.of(2024, 3, 15))
                .entryAgeDays(30)
                .initialAnimalCount(500)
                .currentAnimalCount(currentCount)
                .slaughterDate(slaughterDate)
                .status(status)
                .build();
    }
}

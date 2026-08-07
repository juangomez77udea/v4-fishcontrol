package com.jcgj.fishControl.msvc_batches.service;

import com.jcgj.fishControl.msvc_batches.dto.BatchRequestDto;
import com.jcgj.fishControl.msvc_batches.dto.BatchResponseDto;
import com.jcgj.fishControl.msvc_batches.entity.Batch;
import com.jcgj.fishControl.msvc_batches.entity.BatchStatus;
import com.jcgj.fishControl.msvc_batches.entity.FishSpecies;
import com.jcgj.fishControl.msvc_batches.exception.BatchAlreadyClosedException;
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
@DisplayName("HU-04 — updateBatch")
class BatchServiceUpdateTest {

    @Mock
    private BatchRepository batchRepository;

    @Mock
    private BatchMapper batchMapper;

    @InjectMocks
    private BatchServiceImpl batchService;

    @Test
    @DisplayName("CA-04-1: Devuelve el objeto actualizado")
    void updateBatch_returnsUpdatedObject() {
        Batch existing = buildBatch(1L, BatchStatus.ACTIVE, 500, 500, null);
        BatchRequestDto dto = buildRequest(FishSpecies.TRUCHA, LocalDate.of(2024, 4, 1), 45, 600);
        Batch saved = buildBatch(1L, BatchStatus.ACTIVE, 600, 600, null);
        BatchResponseDto response = buildDto(1L, FishSpecies.TRUCHA, LocalDate.of(2024, 4, 1), 45, 600, 600, null, BatchStatus.ACTIVE);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(batchRepository.save(existing)).thenReturn(saved);
        when(batchMapper.toResponseDto(saved)).thenReturn(response);

        BatchResponseDto result = batchService.updateBatch(1L, dto);

        assertThat(result.getFishSpecies()).isEqualTo(FishSpecies.TRUCHA);
        assertThat(result.getEntryAgeDays()).isEqualTo(45);
        assertThat(result.getInitialAnimalCount()).isEqualTo(600);
    }

    @Test
    @DisplayName("CA-04-2: Sin muertes, actualiza initialAnimalCount y currentAnimalCount")
    void updateBatch_noMortality_updatesBothCounts() {
        Batch existing = buildBatch(1L, BatchStatus.ACTIVE, 500, 500, null);
        BatchRequestDto dto = buildRequest(FishSpecies.TILAPIA, LocalDate.of(2024, 3, 15), 30, 600);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(batchRepository.save(existing)).thenReturn(existing);
        when(batchMapper.toResponseDto(existing)).thenReturn(buildDto(1L, FishSpecies.TILAPIA, LocalDate.of(2024, 3, 15), 30, 600, 600, null, BatchStatus.ACTIVE));

        batchService.updateBatch(1L, dto);

        assertThat(existing.getInitialAnimalCount()).isEqualTo(600);
        assertThat(existing.getCurrentAnimalCount()).isEqualTo(600);
    }

    @Test
    @DisplayName("CA-04-3: Con muertes, solo actualiza initialAnimalCount; currentAnimalCount se mantiene")
    void updateBatch_withMortality_onlyUpdatesInitialCount() {
        Batch existing = buildBatch(1L, BatchStatus.ACTIVE, 500, 450, null);
        BatchRequestDto dto = buildRequest(FishSpecies.TILAPIA, LocalDate.of(2024, 3, 15), 30, 600);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(batchRepository.save(existing)).thenReturn(existing);
        when(batchMapper.toResponseDto(existing)).thenReturn(buildDto(1L, FishSpecies.TILAPIA, LocalDate.of(2024, 3, 15), 30, 600, 450, null, BatchStatus.ACTIVE));

        batchService.updateBatch(1L, dto);

        assertThat(existing.getInitialAnimalCount()).isEqualTo(600);
        assertThat(existing.getCurrentAnimalCount()).isEqualTo(450);
    }

    @Test
    @DisplayName("CA-04-4: Solo se pueden modificar lotes ACTIVE")
    void updateBatch_activeOnly() {
        Batch existing = buildBatch(1L, BatchStatus.ACTIVE, 500, 500, null);
        BatchRequestDto dto = buildRequest(FishSpecies.TRUCHA, LocalDate.of(2024, 4, 1), 45, 600);
        Batch saved = buildBatch(1L, BatchStatus.ACTIVE, 600, 600, null);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(batchRepository.save(existing)).thenReturn(saved);
        when(batchMapper.toResponseDto(saved)).thenReturn(mock(BatchResponseDto.class));

        batchService.updateBatch(1L, dto);

        verify(batchRepository).save(existing);
    }

    @Test
    @DisplayName("CR-04-1: Lanza BatchNotFoundException cuando el ID no existe")
    void updateBatch_throwsNotFound() {
        when(batchRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> batchService.updateBatch(99L, mock(BatchRequestDto.class)))
                .isInstanceOf(BatchNotFoundException.class)
                .hasMessageContaining("99");

        verify(batchRepository, never()).save(any());
    }

    @Test
    @DisplayName("CR-04-2: Lanza BatchAlreadyClosedException cuando el lote está SLAUGHTERED")
    void updateBatch_throwsAlreadyClosed() {
        Batch existing = buildBatch(1L, BatchStatus.SLAUGHTERED, 500, 500, LocalDate.of(2024, 6, 1));

        when(batchRepository.findById(1L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> batchService.updateBatch(1L, mock(BatchRequestDto.class)))
                .isInstanceOf(BatchAlreadyClosedException.class)
                .hasMessageContaining("faenado");

        verify(batchRepository, never()).save(any());
    }

    private Batch buildBatch(Long id, BatchStatus status, int initialCount, int currentCount, LocalDate slaughterDate) {
        return Batch.builder()
                .id(id)
                .fishSpecies(FishSpecies.TILAPIA)
                .entryDate(LocalDate.of(2024, 3, 15))
                .entryAgeDays(30)
                .initialAnimalCount(initialCount)
                .currentAnimalCount(currentCount)
                .slaughterDate(slaughterDate)
                .status(status)
                .build();
    }

    private BatchRequestDto buildRequest(FishSpecies species, LocalDate entryDate, int entryAgeDays, int initialCount) {
        return BatchRequestDto.builder()
                .fishSpecies(species)
                .entryDate(entryDate)
                .entryAgeDays(entryAgeDays)
                .initialAnimalCount(initialCount)
                .build();
    }

    private BatchResponseDto buildDto(Long id, FishSpecies species, LocalDate entryDate, int entryAgeDays,
                                      int initialCount, int currentCount, LocalDate slaughterDate, BatchStatus status) {
        return BatchResponseDto.builder()
                .id(id)
                .fishSpecies(species)
                .entryDate(entryDate)
                .entryAgeDays(entryAgeDays)
                .initialAnimalCount(initialCount)
                .currentAnimalCount(currentCount)
                .slaughterDate(slaughterDate)
                .status(status)
                .build();
    }
}

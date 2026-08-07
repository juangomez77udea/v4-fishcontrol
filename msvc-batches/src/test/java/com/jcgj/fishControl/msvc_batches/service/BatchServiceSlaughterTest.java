package com.jcgj.fishControl.msvc_batches.service;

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
@DisplayName("HU-05 — registerSlaughter")
class BatchServiceSlaughterTest {

    @Mock
    private BatchRepository batchRepository;

    @Mock
    private BatchMapper batchMapper;

    @InjectMocks
    private BatchServiceImpl batchService;

    @Test
    @DisplayName("CA-05-1: Cambia el estado a SLAUGHTERED")
    void registerSlaughter_changesStatusToSlaughtered() {
        Batch existing = buildBatch(1L, BatchStatus.ACTIVE, null);
        LocalDate slaughterDate = LocalDate.of(2024, 6, 20);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(batchRepository.save(existing)).thenReturn(existing);
        when(batchMapper.toResponseDto(existing)).thenReturn(buildDto(1L, BatchStatus.SLAUGHTERED, slaughterDate));

        batchService.registerSlaughter(1L, slaughterDate);

        assertThat(existing.getStatus()).isEqualTo(BatchStatus.SLAUGHTERED);
    }

    @Test
    @DisplayName("CA-05-2: Persiste la fecha de faenado")
    void registerSlaughter_persistsSlaughterDate() {
        Batch existing = buildBatch(1L, BatchStatus.ACTIVE, null);
        LocalDate slaughterDate = LocalDate.of(2024, 6, 20);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(batchRepository.save(existing)).thenReturn(existing);
        when(batchMapper.toResponseDto(existing)).thenReturn(buildDto(1L, BatchStatus.SLAUGHTERED, slaughterDate));

        batchService.registerSlaughter(1L, slaughterDate);

        assertThat(existing.getSlaughterDate()).isEqualTo(slaughterDate);
    }

    @Test
    @DisplayName("CA-05-3: Una vez faenado, no se puede revertir a ACTIVE")
    void registerSlaughter_cannotRevertToActive() {
        Batch existing = buildBatch(1L, BatchStatus.ACTIVE, null);
        LocalDate slaughterDate = LocalDate.of(2024, 6, 20);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(batchRepository.save(existing)).thenReturn(existing);
        when(batchMapper.toResponseDto(existing)).thenReturn(buildDto(1L, BatchStatus.SLAUGHTERED, slaughterDate));

        batchService.registerSlaughter(1L, slaughterDate);

        assertThat(existing.getStatus()).isEqualTo(BatchStatus.SLAUGHTERED);
        assertThat(existing.getSlaughterDate()).isEqualTo(slaughterDate);

        verify(batchRepository, times(1)).save(existing);
    }

    @Test
    @DisplayName("CA-05-4: Acepta fecha actual o pasada")
    void registerSlaughter_acceptsCurrentOrPastDate() {
        Batch existing = buildBatch(1L, BatchStatus.ACTIVE, null);
        LocalDate today = LocalDate.now();
        LocalDate pastDate = LocalDate.of(2024, 6, 1);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(batchRepository.save(existing)).thenReturn(existing);
        when(batchMapper.toResponseDto(existing)).thenReturn(buildDto(1L, BatchStatus.SLAUGHTERED, today));

        batchService.registerSlaughter(1L, today);

        assertThat(existing.getSlaughterDate()).isEqualTo(today);
        assertThat(existing.getStatus()).isEqualTo(BatchStatus.SLAUGHTERED);
        verify(batchRepository, times(1)).save(existing);
    }

    @Test
    @DisplayName("CR-05-1: Lanza BatchNotFoundException cuando el ID no existe")
    void registerSlaughter_throwsNotFound() {
        when(batchRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> batchService.registerSlaughter(99L, LocalDate.now()))
                .isInstanceOf(BatchNotFoundException.class)
                .hasMessageContaining("99");

        verify(batchRepository, never()).save(any());
    }

    @Test
    @DisplayName("CR-05-2: Lanza BatchAlreadyClosedException cuando ya está SLAUGHTERED")
    void registerSlaughter_throwsAlreadyClosed() {
        Batch existing = buildBatch(1L, BatchStatus.SLAUGHTERED, LocalDate.of(2024, 6, 1));

        when(batchRepository.findById(1L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> batchService.registerSlaughter(1L, LocalDate.of(2024, 7, 1)))
                .isInstanceOf(BatchAlreadyClosedException.class)
                .hasMessageContaining("faenado");

        verify(batchRepository, never()).save(any());
    }

    private Batch buildBatch(Long id, BatchStatus status, LocalDate slaughterDate) {
        return Batch.builder()
                .id(id)
                .fishSpecies(FishSpecies.TILAPIA)
                .entryDate(LocalDate.of(2024, 3, 15))
                .entryAgeDays(30)
                .initialAnimalCount(500)
                .currentAnimalCount(500)
                .slaughterDate(slaughterDate)
                .status(status)
                .build();
    }

    private BatchResponseDto buildDto(Long id, BatchStatus status, LocalDate slaughterDate) {
        return BatchResponseDto.builder()
                .id(id)
                .fishSpecies(FishSpecies.TILAPIA)
                .entryDate(LocalDate.of(2024, 3, 15))
                .entryAgeDays(30)
                .initialAnimalCount(500)
                .currentAnimalCount(500)
                .slaughterDate(slaughterDate)
                .status(status)
                .build();
    }
}

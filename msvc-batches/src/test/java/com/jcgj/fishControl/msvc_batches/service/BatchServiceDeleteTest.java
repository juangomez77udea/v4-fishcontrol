package com.jcgj.fishControl.msvc_batches.service;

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

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("HU-06 — deleteBatch")
class BatchServiceDeleteTest {

    @Mock
    private BatchRepository batchRepository;

    @Mock
    private BatchMapper batchMapper;

    @InjectMocks
    private BatchServiceImpl batchService;

    @Test
    @DisplayName("CA-06-1: Elimina exitosamente — no lanza excepción")
    void deleteBatch_success() {
        Batch existing = buildBatch(1L, BatchStatus.ACTIVE, null);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(existing));

        batchService.deleteBatch(1L);

        verify(batchRepository, times(1)).delete(existing);
    }

    @Test
    @DisplayName("CA-06-3: Elimina lote ACTIVE correctamente")
    void deleteBatch_activeBatch() {
        Batch active = buildBatch(1L, BatchStatus.ACTIVE, null);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(active));

        batchService.deleteBatch(1L);

        verify(batchRepository).delete(active);
    }

    @Test
    @DisplayName("CA-06-3: Elimina lote SLAUGHTERED correctamente")
    void deleteBatch_slaughteredBatch() {
        Batch slaughtered = buildBatch(1L, BatchStatus.SLAUGHTERED, LocalDate.of(2024, 6, 1));

        when(batchRepository.findById(1L)).thenReturn(Optional.of(slaughtered));

        batchService.deleteBatch(1L);

        verify(batchRepository).delete(slaughtered);
    }

    @Test
    @DisplayName("CR-06-1: Lanza BatchNotFoundException cuando el ID no existe")
    void deleteBatch_throwsNotFound() {
        when(batchRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> batchService.deleteBatch(99L))
                .isInstanceOf(BatchNotFoundException.class)
                .hasMessageContaining("99");

        verify(batchRepository, never()).delete(any());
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
}

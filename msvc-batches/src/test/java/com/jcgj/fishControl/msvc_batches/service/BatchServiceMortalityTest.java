package com.jcgj.fishControl.msvc_batches.service;

import com.jcgj.fishControl.msvc_batches.dto.BatchResponseDto;
import com.jcgj.fishControl.msvc_batches.entity.Batch;
import com.jcgj.fishControl.msvc_batches.entity.BatchStatus;
import com.jcgj.fishControl.msvc_batches.entity.FishSpecies;
import com.jcgj.fishControl.msvc_batches.exception.BatchAlreadyClosedException;
import com.jcgj.fishControl.msvc_batches.exception.BatchNotFoundException;
import com.jcgj.fishControl.msvc_batches.exception.InvalidMortalityCountException;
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
@DisplayName("HU-07 — applyMortality")
class BatchServiceMortalityTest {

    @Mock
    private BatchRepository batchRepository;

    @Mock
    private BatchMapper batchMapper;

    @InjectMocks
    private BatchServiceImpl batchService;

    @Test
    @DisplayName("CA-07-1: Decrementa currentAnimalCount en deadCount")
    void applyMortality_decrementsCurrentCount() {
        Batch batch = buildBatch(1L, BatchStatus.ACTIVE, 500, null);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(batch));
        when(batchRepository.save(batch)).thenReturn(batch);
        when(batchMapper.toResponseDto(batch)).thenReturn(buildDto(1L, 485));

        BatchResponseDto result = batchService.applyMortality(1L, 15);

        assertThat(batch.getCurrentAnimalCount()).isEqualTo(485);
        assertThat(result.getCurrentAnimalCount()).isEqualTo(485);
    }

    @Test
    @DisplayName("CA-07-2: Múltiples llamadas descuentan progresivamente")
    void applyMortality_accumulates() {
        Batch batch = buildBatch(1L, BatchStatus.ACTIVE, 500, null);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(batch));
        when(batchRepository.save(batch)).thenReturn(batch);
        when(batchMapper.toResponseDto(batch)).thenReturn(buildDto(1L, 485), buildDto(1L, 465));

        batchService.applyMortality(1L, 15);
        assertThat(batch.getCurrentAnimalCount()).isEqualTo(485);

        batchService.applyMortality(1L, 20);
        assertThat(batch.getCurrentAnimalCount()).isEqualTo(465);

        verify(batchRepository, times(2)).save(batch);
    }

    @Test
    @DisplayName("CA-07-3: currentAnimalCount puede llegar a 0")
    void applyMortality_canReachZero() {
        Batch batch = buildBatch(1L, BatchStatus.ACTIVE, 10, null);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(batch));
        when(batchRepository.save(batch)).thenReturn(batch);
        when(batchMapper.toResponseDto(batch)).thenReturn(buildDto(1L, 0));

        BatchResponseDto result = batchService.applyMortality(1L, 10);

        assertThat(batch.getCurrentAnimalCount()).isZero();
    }

    @Test
    @DisplayName("CA-07-4: Solo aplica a lotes ACTIVE")
    void applyMortality_activeOnly() {
        Batch batch = buildBatch(1L, BatchStatus.ACTIVE, 500, null);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(batch));
        when(batchRepository.save(batch)).thenReturn(batch);
        when(batchMapper.toResponseDto(batch)).thenReturn(buildDto(1L, 480));

        batchService.applyMortality(1L, 20);

        assertThat(batch.getCurrentAnimalCount()).isEqualTo(480);
        verify(batchRepository).save(batch);
    }

    @Test
    @DisplayName("CA-07-5: Respuesta incluye currentAnimalCount actualizado")
    void applyMortality_responseIncludesUpdatedCount() {
        Batch batch = buildBatch(1L, BatchStatus.ACTIVE, 500, null);
        BatchResponseDto response = buildDto(1L, 460);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(batch));
        when(batchRepository.save(batch)).thenReturn(batch);
        when(batchMapper.toResponseDto(batch)).thenReturn(response);

        BatchResponseDto result = batchService.applyMortality(1L, 40);

        assertThat(result.getCurrentAnimalCount()).isEqualTo(460);
        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("CR-07-1: Lanza BatchNotFoundException cuando el ID no existe")
    void applyMortality_throwsNotFound() {
        when(batchRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> batchService.applyMortality(99L, 10))
                .isInstanceOf(BatchNotFoundException.class)
                .hasMessageContaining("99");

        verify(batchRepository, never()).save(any());
    }

    @Test
    @DisplayName("CR-07-2: Lanza BatchAlreadyClosedException cuando el lote está SLAUGHTERED")
    void applyMortality_throwsAlreadyClosed() {
        Batch batch = buildBatch(1L, BatchStatus.SLAUGHTERED, 500, LocalDate.of(2024, 6, 1));

        when(batchRepository.findById(1L)).thenReturn(Optional.of(batch));

        assertThatThrownBy(() -> batchService.applyMortality(1L, 10))
                .isInstanceOf(BatchAlreadyClosedException.class)
                .hasMessageContaining("faenado");

        verify(batchRepository, never()).save(any());
    }

    @Test
    @DisplayName("CR-07-3: Lanza InvalidMortalityCountException cuando deadCount > currentAnimalCount")
    void applyMortality_throwsInvalidCount() {
        Batch batch = buildBatch(1L, BatchStatus.ACTIVE, 100, null);

        when(batchRepository.findById(1L)).thenReturn(Optional.of(batch));

        assertThatThrownBy(() -> batchService.applyMortality(1L, 150))
                .isInstanceOf(InvalidMortalityCountException.class)
                .hasMessageContaining("150")
                .hasMessageContaining("100");

        verify(batchRepository, never()).save(any());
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

    private BatchResponseDto buildDto(Long id, int currentCount) {
        return BatchResponseDto.builder()
                .id(id)
                .currentAnimalCount(currentCount)
                .build();
    }
}

package com.jcgj.fishControl.msvc_batches.service;

import com.jcgj.fishControl.msvc_batches.dto.BatchResponseDto;
import com.jcgj.fishControl.msvc_batches.entity.Batch;
import com.jcgj.fishControl.msvc_batches.entity.BatchStatus;
import com.jcgj.fishControl.msvc_batches.entity.FishSpecies;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("HU-02 — getAllBatches")
class BatchServiceGetAllTest {

    @Mock
    private BatchRepository batchRepository;

    @Mock
    private BatchMapper batchMapper;

    @InjectMocks
    private BatchServiceImpl batchService;

    @Test
    @DisplayName("CA-02-1: Devuelve lista de todos los lotes (activos y faenados)")
    void getAllBatches_returnsAllBatches() {
        Batch active = buildBatch(1L, BatchStatus.ACTIVE, null);
        Batch slaughtered = buildBatch(2L, BatchStatus.SLAUGHTERED, LocalDate.of(2024, 6, 1));
        BatchResponseDto activeDto = buildDto(1L, BatchStatus.ACTIVE, null);
        BatchResponseDto slaughteredDto = buildDto(2L, BatchStatus.SLAUGHTERED, LocalDate.of(2024, 6, 1));

        when(batchRepository.findAll()).thenReturn(List.of(active, slaughtered));
        when(batchMapper.toResponseDto(active)).thenReturn(activeDto);
        when(batchMapper.toResponseDto(slaughtered)).thenReturn(slaughteredDto);

        List<BatchResponseDto> result = batchService.getAllBatches();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getStatus()).isEqualTo(BatchStatus.ACTIVE);
        assertThat(result.get(1).getStatus()).isEqualTo(BatchStatus.SLAUGHTERED);
        verify(batchRepository, times(1)).findAll();
    }

    @Test
    @DisplayName("CA-02-2: Devuelve lista vacía cuando no hay lotes")
    void getAllBatches_returnsEmptyList() {
        when(batchRepository.findAll()).thenReturn(List.of());

        List<BatchResponseDto> result = batchService.getAllBatches();

        assertThat(result).isEmpty();
        verify(batchRepository, times(1)).findAll();
        verifyNoInteractions(batchMapper);
    }

    @Test
    @DisplayName("CA-02-3: Cada objeto contiene todos los campos de BatchResponseDto")
    void getAllBatches_returnsCompleteFields() {
        Batch batch = buildBatch(1L, BatchStatus.ACTIVE, null);
        BatchResponseDto dto = buildDto(1L, BatchStatus.ACTIVE, null);

        when(batchRepository.findAll()).thenReturn(List.of(batch));
        when(batchMapper.toResponseDto(batch)).thenReturn(dto);

        List<BatchResponseDto> result = batchService.getAllBatches();

        assertThat(result).hasSize(1);
        BatchResponseDto item = result.get(0);
        assertThat(item.getId()).isEqualTo(1L);
        assertThat(item.getFishSpecies()).isEqualTo(FishSpecies.TILAPIA);
        assertThat(item.getEntryDate()).isEqualTo(LocalDate.of(2024, 3, 15));
        assertThat(item.getEntryAgeDays()).isEqualTo(30);
        assertThat(item.getInitialAnimalCount()).isEqualTo(500);
        assertThat(item.getCurrentAnimalCount()).isEqualTo(500);
        assertThat(item.getSlaughterDate()).isNull();
        assertThat(item.getStatus()).isEqualTo(BatchStatus.ACTIVE);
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

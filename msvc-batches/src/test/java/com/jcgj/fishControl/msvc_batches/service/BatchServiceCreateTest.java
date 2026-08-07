package com.jcgj.fishControl.msvc_batches.service;

import com.jcgj.fishControl.msvc_batches.dto.BatchRequestDto;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("HU-01 — createBatch")
class BatchServiceCreateTest {

    @Mock
    private BatchRepository batchRepository;

    @Mock
    private BatchMapper batchMapper;

    @InjectMocks
    private BatchServiceImpl batchService;

    @Captor
    private ArgumentCaptor<Batch> batchCaptor;

    @Test
    @DisplayName("CA-01-1: Crea el lote y devuelve objeto completo con id generado")
    void createBatch_returnsFullObjectWithId() {
        BatchRequestDto dto = buildRequest();
        Batch entity = buildEntity(null);
        Batch saved = buildEntity(1L);
        BatchResponseDto response = buildResponse(1L);

        when(batchMapper.toEntity(dto)).thenReturn(entity);
        when(batchRepository.save(entity)).thenReturn(saved);
        when(batchMapper.toResponseDto(saved)).thenReturn(response);

        BatchResponseDto result = batchService.createBatch(dto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getFishSpecies()).isEqualTo(FishSpecies.TILAPIA);
        assertThat(result.getEntryDate()).isEqualTo(LocalDate.of(2024, 3, 15));
        assertThat(result.getEntryAgeDays()).isEqualTo(30);
        assertThat(result.getInitialAnimalCount()).isEqualTo(500);
        verify(batchRepository).save(entity);
    }

    @Test
    @DisplayName("CA-01-2: currentAnimalCount se inicializa igual a initialAnimalCount")
    void createBatch_initializesCurrentAnimalCount() {
        BatchRequestDto dto = buildRequest();
        Batch entity = Batch.builder()
                .fishSpecies(FishSpecies.TILAPIA)
                .entryDate(LocalDate.of(2024, 3, 15))
                .entryAgeDays(30)
                .initialAnimalCount(500)
                .currentAnimalCount(500)
                .status(BatchStatus.ACTIVE)
                .build();

        when(batchMapper.toEntity(dto)).thenReturn(entity);
        when(batchRepository.save(any())).thenReturn(entity);
        when(batchMapper.toResponseDto(any())).thenReturn(buildResponse(1L));

        batchService.createBatch(dto);

        verify(batchMapper).toEntity(dto);
        assertThat(entity.getCurrentAnimalCount()).isEqualTo(entity.getInitialAnimalCount());
    }

    @Test
    @DisplayName("CA-01-3: status se establece como ACTIVE")
    void createBatch_setsStatusActive() {
        BatchRequestDto dto = buildRequest();
        Batch entity = buildEntity(null);

        when(batchMapper.toEntity(dto)).thenReturn(entity);
        when(batchRepository.save(entity)).thenReturn(entity);
        when(batchMapper.toResponseDto(entity)).thenReturn(buildResponse(1L));

        batchService.createBatch(dto);

        assertThat(entity.getStatus()).isEqualTo(BatchStatus.ACTIVE);
    }

    @Test
    @DisplayName("CA-01-4: slaughterDate es null al crearse")
    void createBatch_slaughterDateIsNull() {
        BatchRequestDto dto = buildRequest();
        Batch entity = buildEntity(null);

        when(batchMapper.toEntity(dto)).thenReturn(entity);
        when(batchRepository.save(entity)).thenReturn(entity);
        when(batchMapper.toResponseDto(entity)).thenReturn(buildResponse(1L));

        batchService.createBatch(dto);

        assertThat(entity.getSlaughterDate()).isNull();
    }

    @Test
    @DisplayName("CA-01-5: El lote se persiste en la base de datos")
    void createBatch_persistsEntity() {
        BatchRequestDto dto = buildRequest();
        Batch entity = buildEntity(null);
        Batch saved = buildEntity(1L);

        when(batchMapper.toEntity(dto)).thenReturn(entity);
        when(batchRepository.save(entity)).thenReturn(saved);
        when(batchMapper.toResponseDto(saved)).thenReturn(buildResponse(1L));

        batchService.createBatch(dto);

        verify(batchRepository, times(1)).save(entity);
    }

    @Test
    @DisplayName("CA-01-6: Acepta cualquier valor válido de FishSpecies")
    void createBatch_acceptsValidFishSpecies() {
        for (FishSpecies species : FishSpecies.values()) {
            BatchRequestDto dto = BatchRequestDto.builder()
                    .fishSpecies(species)
                    .entryDate(LocalDate.of(2024, 3, 15))
                    .entryAgeDays(30)
                    .initialAnimalCount(500)
                    .build();
            Batch entity = buildEntity(null);
            entity.setFishSpecies(species);
            Batch saved = buildEntity(1L);
            saved.setFishSpecies(species);

            when(batchMapper.toEntity(dto)).thenReturn(entity);
            when(batchRepository.save(entity)).thenReturn(saved);
            when(batchMapper.toResponseDto(saved)).thenReturn(
                    BatchResponseDto.builder().id(1L).fishSpecies(species).build());

            BatchResponseDto result = batchService.createBatch(dto);

            assertThat(result.getFishSpecies()).isEqualTo(species);
        }
    }

    @Test
    @DisplayName("Mapper convierte correctamente DTO a entidad con valores por defecto")
    void mapper_toEntity_setsDefaults() {
        BatchMapper realMapper = new BatchMapper();
        BatchRequestDto dto = buildRequest();
        Batch entity = realMapper.toEntity(dto);

        assertThat(entity.getFishSpecies()).isEqualTo(FishSpecies.TILAPIA);
        assertThat(entity.getEntryDate()).isEqualTo(LocalDate.of(2024, 3, 15));
        assertThat(entity.getEntryAgeDays()).isEqualTo(30);
        assertThat(entity.getInitialAnimalCount()).isEqualTo(500);
        assertThat(entity.getCurrentAnimalCount()).isEqualTo(500);
        assertThat(entity.getStatus()).isEqualTo(BatchStatus.ACTIVE);
        assertThat(entity.getSlaughterDate()).isNull();
        assertThat(entity.getId()).isNull();
    }

    private BatchRequestDto buildRequest() {
        return BatchRequestDto.builder()
                .fishSpecies(FishSpecies.TILAPIA)
                .entryDate(LocalDate.of(2024, 3, 15))
                .entryAgeDays(30)
                .initialAnimalCount(500)
                .build();
    }

    private Batch buildEntity(Long id) {
        return Batch.builder()
                .id(id)
                .fishSpecies(FishSpecies.TILAPIA)
                .entryDate(LocalDate.of(2024, 3, 15))
                .entryAgeDays(30)
                .initialAnimalCount(500)
                .currentAnimalCount(500)
                .status(BatchStatus.ACTIVE)
                .build();
    }

    private BatchResponseDto buildResponse(Long id) {
        return BatchResponseDto.builder()
                .id(id)
                .fishSpecies(FishSpecies.TILAPIA)
                .entryDate(LocalDate.of(2024, 3, 15))
                .entryAgeDays(30)
                .initialAnimalCount(500)
                .currentAnimalCount(500)
                .status(BatchStatus.ACTIVE)
                .build();
    }
}

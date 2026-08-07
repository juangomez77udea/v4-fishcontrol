package com.jcgj.fishControl.msvc_batches.service.impl;

import com.jcgj.fishControl.msvc_batches.dto.BatchRequestDto;
import com.jcgj.fishControl.msvc_batches.dto.BatchResponseDto;
import com.jcgj.fishControl.msvc_batches.entity.Batch;
import com.jcgj.fishControl.msvc_batches.entity.BatchStatus;
import com.jcgj.fishControl.msvc_batches.exception.BatchAlreadyClosedException;
import com.jcgj.fishControl.msvc_batches.exception.BatchNotFoundException;
import com.jcgj.fishControl.msvc_batches.exception.InvalidMortalityCountException;
import com.jcgj.fishControl.msvc_batches.mapper.BatchMapper;
import com.jcgj.fishControl.msvc_batches.repository.BatchRepository;
import com.jcgj.fishControl.msvc_batches.service.BatchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BatchServiceImpl implements BatchService {

    private final BatchRepository batchRepository;
    private final BatchMapper batchMapper;

    @Override
    @Transactional
    public BatchResponseDto createBatch(BatchRequestDto dto) {
        log.debug("Creando nuevo lote: especie={}, cantidad={}", dto.getFishSpecies(), dto.getInitialAnimalCount());
        Batch batch = batchMapper.toEntity(dto);
        Batch saved = batchRepository.save(batch);
        log.info("Lote creado con ID={}", saved.getId());
        return batchMapper.toResponseDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BatchResponseDto> getAllBatches() {
        return batchRepository.findAll()
                .stream()
                .map(batchMapper::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BatchResponseDto getBatchById(Long id) {
        Batch batch = findOrThrow(id);
        return batchMapper.toResponseDto(batch);
    }

    @Override
    @Transactional
    public BatchResponseDto updateBatch(Long id, BatchRequestDto dto) {
        Batch batch = findOrThrow(id);
        assertActive(batch);

        batch.setFishSpecies(dto.getFishSpecies());
        batch.setEntryDate(dto.getEntryDate());
        batch.setEntryAgeDays(dto.getEntryAgeDays());

        if (batch.getCurrentAnimalCount().equals(batch.getInitialAnimalCount())) {
            batch.setCurrentAnimalCount(dto.getInitialAnimalCount());
        }
        batch.setInitialAnimalCount(dto.getInitialAnimalCount());

        return batchMapper.toResponseDto(batchRepository.save(batch));
    }

    @Override
    @Transactional
    public BatchResponseDto registerSlaughter(Long id, LocalDate slaughterDate) {
        Batch batch = findOrThrow(id);
        assertActive(batch);

        batch.setSlaughterDate(slaughterDate);
        batch.setStatus(BatchStatus.SLAUGHTERED);
        log.info("Lote ID={} marcado como SLAUGHTERED en fecha={}", id, slaughterDate);
        return batchMapper.toResponseDto(batchRepository.save(batch));
    }

    @Override
    @Transactional
    public void deleteBatch(Long id) {
        Batch batch = findOrThrow(id);
        batchRepository.delete(batch);
        log.info("Lote ID={} eliminado", id);
    }

    @Override
    @Transactional
    public BatchResponseDto applyMortality(Long id, Integer deadCount) {
        Batch batch = findOrThrow(id);
        assertActive(batch);

        int remaining = batch.getCurrentAnimalCount() - deadCount;
        if (remaining < 0) {
            throw new InvalidMortalityCountException(
                    "La cantidad de muertes (" + deadCount + ") supera los animales actuales ("
                            + batch.getCurrentAnimalCount() + ") del lote ID=" + id);
        }

        batch.setCurrentAnimalCount(remaining);
        log.info("Mortalidad aplicada al lote ID={}: -{} animales. Restantes: {}", id, deadCount, remaining);
        return batchMapper.toResponseDto(batchRepository.save(batch));
    }

    private Batch findOrThrow(Long id) {
        return batchRepository.findById(id)
                .orElseThrow(() -> new BatchNotFoundException("Lote no encontrado con ID: " + id));
    }

    private void assertActive(Batch batch) {
        if (batch.getStatus() == BatchStatus.SLAUGHTERED) {
            throw new BatchAlreadyClosedException(
                    "El lote ID=" + batch.getId() + " ya fue faenado y no puede modificarse.");
        }
    }
}

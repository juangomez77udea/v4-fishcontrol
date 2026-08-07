package com.jcgj.fishControl.msvc_ponds.service.impl;

import com.jcgj.fishControl.msvc_ponds.client.BatchesClient;
import com.jcgj.fishControl.msvc_ponds.dto.*;
import com.jcgj.fishControl.msvc_ponds.entity.Pond;
import com.jcgj.fishControl.msvc_ponds.entity.PondStatus;
import com.jcgj.fishControl.msvc_ponds.exception.InvalidTransferException;
import com.jcgj.fishControl.msvc_ponds.exception.PondNotFoundException;
import com.jcgj.fishControl.msvc_ponds.exception.PondOccupiedException;
import com.jcgj.fishControl.msvc_ponds.mapper.PondMapper;
import com.jcgj.fishControl.msvc_ponds.repository.PondRepository;
import com.jcgj.fishControl.msvc_ponds.service.PondService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PondServiceImpl implements PondService {

    private final PondRepository pondRepository;
    private final PondMapper pondMapper;
    private final BatchesClient batchesClient;

    @Override
    @Transactional
    public PondResponseDto createPond(PondRequestDto dto) {
        Pond pond = pondMapper.toEntity(dto);
        Pond saved = pondRepository.save(pond);
        log.info("Estanque creado con ID={}, tipo={}", saved.getId(), saved.getPondType());
        return pondMapper.toResponseDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PondResponseDto> getAllPonds() {
        return pondRepository.findAll()
                .stream()
                .map(pondMapper::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PondResponseDto getPondById(Long id) {
        Pond pond = findOrThrow(id);
        return pondMapper.toResponseDto(pond);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PondResponseDto> getPondsByBatch(Long batchId) {
        return pondRepository.findByBatchId(batchId)
                .stream()
                .map(pondMapper::toResponseDto)
                .toList();
    }

    @Override
    @Transactional
    public PondResponseDto assignBatchToPond(Long pondId, AssignBatchDto dto) {
        Pond pond = findOrThrow(pondId);

        if (pond.getStatus() != PondStatus.AVAILABLE) {
            throw new PondOccupiedException(
                    "El estanque ID=" + pondId + " ya está ocupado y no puede recibir un nuevo lote.");
        }

        Integer batchCount = batchesClient.getBatchCurrentAnimalCount(dto.getBatchId());
        if (batchCount == null) {
            throw new PondNotFoundException(
                    "El lote ID=" + dto.getBatchId() + " no existe en msvc-batches.");
        }
        if (dto.getAnimalCount() > batchCount) {
            throw new InvalidTransferException(
                    "La cantidad asignada (" + dto.getAnimalCount()
                            + ") supera los animales disponibles en el lote ID=" + dto.getBatchId()
                            + " (" + batchCount + ").");
        }

        pond.setBatchId(dto.getBatchId());
        pond.setAnimalCount(dto.getAnimalCount());
        pond.setEntryDate(dto.getEntryDate());
        pond.setStatus(PondStatus.OCCUPIED);

        Pond saved = pondRepository.save(pond);
        log.info("Lote ID={} asignado al estanque ID={} con {} animales",
                dto.getBatchId(), pondId, dto.getAnimalCount());
        return pondMapper.toResponseDto(saved);
    }

    @Override
    @Transactional
    public PondResponseDto transferAnimals(Long pondId, TransferRequestDto dto) {
        Pond source = findOrThrow(pondId);

        if (source.getStatus() != PondStatus.OCCUPIED) {
            throw new InvalidTransferException(
                    "El estanque origen ID=" + pondId + " no está ocupado. No se puede trasladar.");
        }

        if (source.getAnimalCount() < dto.getAnimalCount()) {
            throw new InvalidTransferException(
                    "El estanque origen ID=" + pondId + " tiene " + source.getAnimalCount()
                            + " animales, pero se intentaron trasladar " + dto.getAnimalCount() + ".");
        }

        Pond target = findOrThrow(dto.getTargetPondId());

        if (target.getStatus() == PondStatus.OCCUPIED
                && !target.getBatchId().equals(source.getBatchId())) {
            throw new PondOccupiedException(
                    "El estanque destino ID=" + dto.getTargetPondId()
                            + " está ocupado por un lote diferente.");
        }

        source.setAnimalCount(source.getAnimalCount() - dto.getAnimalCount());
        source.setTransferDate(dto.getTransferDate());
        source.setTransferTargetPondId(dto.getTargetPondId());

        if (source.getAnimalCount() == 0) {
            source.setBatchId(null);
            source.setEntryDate(null);
            source.setStatus(PondStatus.AVAILABLE);
        }

        if (target.getStatus() == PondStatus.AVAILABLE) {
            target.setBatchId(source.getBatchId());
            target.setEntryDate(dto.getTransferDate());
            target.setStatus(PondStatus.OCCUPIED);
            target.setAnimalCount(0);
        }
        target.setAnimalCount(target.getAnimalCount() + dto.getAnimalCount());

        pondRepository.save(source);
        Pond savedTarget = pondRepository.save(target);
        log.info("Traslado de {} animales del estanque ID={} al estanque ID={}",
                dto.getAnimalCount(), pondId, dto.getTargetPondId());
        return pondMapper.toResponseDto(savedTarget);
    }

    @Override
    @Transactional
    public PondResponseDto reportMortality(Long pondId, MortalityReportDto dto) {
        Pond pond = findOrThrow(pondId);

        if (pond.getStatus() != PondStatus.OCCUPIED) {
            throw new InvalidTransferException(
                    "El estanque ID=" + pondId + " no está ocupado. No se puede reportar mortalidad.");
        }

        if (pond.getAnimalCount() < dto.getDeadCount()) {
            throw new InvalidTransferException(
                    "El estanque ID=" + pondId + " tiene " + pond.getAnimalCount()
                            + " animales, pero se reportaron " + dto.getDeadCount() + " muertes.");
        }

        batchesClient.applyMortality(pond.getBatchId(), dto.getDeadCount());

        pond.setAnimalCount(pond.getAnimalCount() - dto.getDeadCount());

        if (pond.getAnimalCount() == 0) {
            pond.setBatchId(null);
            pond.setEntryDate(null);
            pond.setStatus(PondStatus.AVAILABLE);
        }

        Pond saved = pondRepository.save(pond);
        log.info("Mortalidad reportada en estanque ID={}: -{} animales. Restantes: {}",
                pondId, dto.getDeadCount(), saved.getAnimalCount());
        return pondMapper.toResponseDto(saved);
    }

    @Override
    @Transactional
    public void deletePond(Long id) {
        Pond pond = findOrThrow(id);

        if (pond.getStatus() != PondStatus.AVAILABLE) {
            throw new PondOccupiedException(
                    "No se puede eliminar el estanque ID=" + id + " porque está ocupado.");
        }

        pondRepository.delete(pond);
        log.info("Estanque ID={} eliminado", id);
    }

    private Pond findOrThrow(Long id) {
        return pondRepository.findById(id)
                .orElseThrow(() -> new PondNotFoundException("Estanque no encontrado con ID: " + id));
    }
}

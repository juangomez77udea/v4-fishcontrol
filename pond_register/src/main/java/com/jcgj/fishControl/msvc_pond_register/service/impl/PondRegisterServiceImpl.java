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
import com.jcgj.fishControl.msvc_pond_register.service.PondRegisterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PondRegisterServiceImpl implements PondRegisterService {

    private final PondRegisterRepository repository;
    private final PondRegisterMapper mapper;
    private final PondsClient pondsClient;

    @Override
    @Transactional
    public PondRegisterResponseDto createDailyRegister(PondRegisterRequestDto dto) {
        PondResponseDto pond = pondsClient.getPond(dto.getPondId());

        if ("AVAILABLE".equals(pond.getStatus())) {
            throw new PondEmptyException("El estanque no tiene un lote activo asignado");
        }

        ProductionStage stage = mapPondTypeToStage(pond.getPondType());
        PondRegister entity = mapper.toEntity(dto, stage);

        Integer currentCount = pond.getAnimalCount();
        Integer mortality = dto.getMortality();
        if (currentCount != null) {
            entity.setLiveAnimalCount(Math.max(0, currentCount - mortality));
        }

        entity = repository.save(entity);

        try {
            pondsClient.reportMortality(dto.getPondId(), dto.getMortality());
        } catch (PondsServiceUnavailableException e) {
            log.error("No se pudo actualizar animales vivos en estanque ID={} tras registrar mortalidad. {}",
                    dto.getPondId(), e.getMessage());
        }

        log.info("Registro diario creado ID={} para estanque ID={}, mortalidad={}",
                entity.getId(), entity.getPondId(), dto.getMortality());
        return mapper.toResponseDto(entity);
    }

    @Override
    @Transactional
    public PondRegisterResponseDto updateWeight(Long id, WeightUpdateDto dto) {
        PondRegister register = repository.findById(id)
                .orElseThrow(() -> new PondRegisterNotFoundException(
                        "Registro no encontrado con ID: " + id));

        PondResponseDto pond = pondsClient.getPond(register.getPondId());

        if (pond.getAnimalCount() == null || pond.getAnimalCount() == 0) {
            throw new NoBiomassCalculationException(
                    "No se puede calcular la biomasa: el estanque no tiene animales activos");
        }

        double biomassKg = (pond.getAnimalCount() * dto.getAverageWeightGrams()) / 1000.0;
        register.setAverageWeightGrams(dto.getAverageWeightGrams());
        register.setCalculatedBiomassKg(biomassKg);
        register = repository.save(register);
        log.info("Peso actualizado para registro ID={}, biomasa={} kg", id, biomassKg);
        return mapper.toResponseDto(register);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PondRegisterResponseDto> getRegistersByPond(Long pondId, LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidDateRangeException(
                    "La fecha de inicio no puede ser posterior a la fecha de fin");
        }

        List<PondRegister> registers;
        if (from != null && to != null) {
            registers = repository.findByPondIdAndDateBetweenOrderByDateAsc(pondId, from, to);
        } else {
            registers = repository.findByPondIdOrderByDateAsc(pondId);
        }

        return registers.stream()
                .map(mapper::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PondRegisterResponseDto getRegisterById(Long id) {
        PondRegister register = repository.findById(id)
                .orElseThrow(() -> new PondRegisterNotFoundException(
                        "Registro no encontrado con ID: " + id));
        return mapper.toResponseDto(register);
    }

    @Override
    @Transactional
    public void deleteRegister(Long id) {
        PondRegister register = repository.findById(id)
                .orElseThrow(() -> new PondRegisterNotFoundException(
                        "Registro no encontrado con ID: " + id));
        repository.delete(register);
        log.info("Registro diario eliminado ID={}", id);
    }

    private ProductionStage mapPondTypeToStage(String pondType) {
        return switch (pondType) {
            case "ALEVINAJE" -> ProductionStage.ALEVINAJE;
            case "LEVANTE" -> ProductionStage.LEVANTE;
            case "ENGORDE" -> ProductionStage.ENGORDE;
            default -> throw new IllegalArgumentException("Tipo de estanque desconocido: " + pondType);
        };
    }
}

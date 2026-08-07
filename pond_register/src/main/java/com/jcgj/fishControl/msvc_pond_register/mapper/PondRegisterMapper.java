package com.jcgj.fishControl.msvc_pond_register.mapper;

import com.jcgj.fishControl.msvc_pond_register.dto.PondRegisterRequestDto;
import com.jcgj.fishControl.msvc_pond_register.dto.PondRegisterResponseDto;
import com.jcgj.fishControl.msvc_pond_register.entity.PondRegister;
import com.jcgj.fishControl.msvc_pond_register.entity.ProductionStage;
import org.springframework.stereotype.Component;

@Component
public class PondRegisterMapper {

    public PondRegister toEntity(PondRegisterRequestDto dto, ProductionStage stage) {
        return PondRegister.builder()
                .pondId(dto.getPondId())
                .stage(stage)
                .date(dto.getDate())
                .mortality(dto.getMortality())
                .foodSuppliedGrams(dto.getFoodSuppliedGrams())
                .build();
    }

    public PondRegisterResponseDto toResponseDto(PondRegister entity) {
        return PondRegisterResponseDto.builder()
                .id(entity.getId())
                .pondId(entity.getPondId())
                .stage(entity.getStage())
                .date(entity.getDate())
                .mortality(entity.getMortality())
                .foodSuppliedGrams(entity.getFoodSuppliedGrams())
                .averageWeightGrams(entity.getAverageWeightGrams())
                .calculatedBiomassKg(entity.getCalculatedBiomassKg())
                .liveAnimalCount(entity.getLiveAnimalCount())
                .build();
    }
}

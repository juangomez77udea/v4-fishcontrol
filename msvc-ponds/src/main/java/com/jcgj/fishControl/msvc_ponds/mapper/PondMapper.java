package com.jcgj.fishControl.msvc_ponds.mapper;

import com.jcgj.fishControl.msvc_ponds.dto.PondRequestDto;
import com.jcgj.fishControl.msvc_ponds.dto.PondResponseDto;
import com.jcgj.fishControl.msvc_ponds.entity.Pond;
import com.jcgj.fishControl.msvc_ponds.entity.PondStatus;
import org.springframework.stereotype.Component;

@Component
public class PondMapper {

    public Pond toEntity(PondRequestDto dto) {
        return Pond.builder()
                .pondType(dto.getPondType())
                .status(PondStatus.AVAILABLE)
                .animalCount(0)
                .build();
    }

    public PondResponseDto toResponseDto(Pond pond) {
        return PondResponseDto.builder()
                .id(pond.getId())
                .pondType(pond.getPondType())
                .batchId(pond.getBatchId())
                .animalCount(pond.getAnimalCount())
                .entryDate(pond.getEntryDate())
                .status(pond.getStatus())
                .transferDate(pond.getTransferDate())
                .transferTargetPondId(pond.getTransferTargetPondId())
                .build();
    }
}

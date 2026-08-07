package com.jcgj.fishControl.msvc_batches.mapper;

import com.jcgj.fishControl.msvc_batches.dto.BatchRequestDto;
import com.jcgj.fishControl.msvc_batches.dto.BatchResponseDto;
import com.jcgj.fishControl.msvc_batches.entity.Batch;
import com.jcgj.fishControl.msvc_batches.entity.BatchStatus;
import org.springframework.stereotype.Component;

@Component
public class BatchMapper {

    public Batch toEntity(BatchRequestDto dto) {
        return Batch.builder()
                .fishSpecies(dto.getFishSpecies())
                .entryDate(dto.getEntryDate())
                .entryAgeDays(dto.getEntryAgeDays())
                .initialAnimalCount(dto.getInitialAnimalCount())
                .currentAnimalCount(dto.getInitialAnimalCount())
                .status(BatchStatus.ACTIVE)
                .build();
    }

    public BatchResponseDto toResponseDto(Batch batch) {
        return BatchResponseDto.builder()
                .id(batch.getId())
                .fishSpecies(batch.getFishSpecies())
                .entryDate(batch.getEntryDate())
                .entryAgeDays(batch.getEntryAgeDays())
                .initialAnimalCount(batch.getInitialAnimalCount())
                .currentAnimalCount(batch.getCurrentAnimalCount())
                .slaughterDate(batch.getSlaughterDate())
                .status(batch.getStatus())
                .build();
    }
}

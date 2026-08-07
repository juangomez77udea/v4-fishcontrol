package com.jcgj.fishControl.msvc_batches.dto;

import com.jcgj.fishControl.msvc_batches.entity.BatchStatus;
import com.jcgj.fishControl.msvc_batches.entity.FishSpecies;
import lombok.*;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BatchResponseDto {
    private Long id;
    private FishSpecies fishSpecies;
    private LocalDate entryDate;
    private Integer entryAgeDays;
    private Integer initialAnimalCount;
    private Integer currentAnimalCount;
    private LocalDate slaughterDate;
    private BatchStatus status;
}

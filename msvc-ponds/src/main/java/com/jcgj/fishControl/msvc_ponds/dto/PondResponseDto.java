package com.jcgj.fishControl.msvc_ponds.dto;

import com.jcgj.fishControl.msvc_ponds.entity.PondStatus;
import com.jcgj.fishControl.msvc_ponds.entity.PondType;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PondResponseDto {
    private Long id;
    private PondType pondType;
    private Long batchId;
    private Integer animalCount;
    private LocalDate entryDate;
    private PondStatus status;
    private LocalDate transferDate;
    private Long transferTargetPondId;
}

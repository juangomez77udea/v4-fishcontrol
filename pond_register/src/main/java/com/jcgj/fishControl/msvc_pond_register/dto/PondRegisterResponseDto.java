package com.jcgj.fishControl.msvc_pond_register.dto;

import com.jcgj.fishControl.msvc_pond_register.entity.ProductionStage;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PondRegisterResponseDto {
    private Long id;
    private Long pondId;
    private ProductionStage stage;
    private LocalDate date;
    private Integer mortality;
    private Double foodSuppliedGrams;
    private Double averageWeightGrams;
    private Double calculatedBiomassKg;
    private Integer liveAnimalCount;
}

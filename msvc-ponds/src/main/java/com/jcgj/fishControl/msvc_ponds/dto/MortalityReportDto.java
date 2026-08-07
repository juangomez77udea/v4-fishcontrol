package com.jcgj.fishControl.msvc_ponds.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MortalityReportDto {

    @NotNull(message = "La cantidad de muertes es obligatoria")
    @Min(value = 1, message = "La cantidad de muertes debe ser al menos 1")
    private Integer deadCount;
}

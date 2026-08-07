package com.jcgj.fishControl.msvc_pond_register.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WeightUpdateDto {

    @NotNull(message = "El peso promedio es obligatorio")
    @DecimalMin(value = "0.0", inclusive = false, message = "El peso promedio debe ser mayor a cero")
    private Double averageWeightGrams;
}

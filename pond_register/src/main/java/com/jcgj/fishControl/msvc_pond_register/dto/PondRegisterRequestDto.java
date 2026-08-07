package com.jcgj.fishControl.msvc_pond_register.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PondRegisterRequestDto {

    @NotNull(message = "El ID del estanque es obligatorio")
    private Long pondId;

    @NotNull(message = "La fecha del registro es obligatoria")
    @PastOrPresent(message = "La fecha del registro no puede ser futura")
    private LocalDate date;

    @NotNull(message = "La mortalidad es obligatoria")
    @Min(value = 0, message = "La mortalidad no puede ser negativa")
    private Integer mortality;

    @NotNull(message = "Los gramos de alimento son obligatorios")
    @DecimalMin(value = "0.0", message = "Los gramos de alimento no pueden ser negativos")
    private Double foodSuppliedGrams;
}
